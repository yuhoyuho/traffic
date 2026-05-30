package com.hotdeal.inventory;

import com.hotdeal.common.ApiException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class InventoryService {
    private static final Long RESERVED = 0L;
    private static final Long SOLD_OUT = 1L;
    private static final Long DUPLICATE_BUYER = 2L;
    private static final Long DEAL_NOT_OPEN = 3L;
    private static final Long DUPLICATE_IDEMPOTENCY_KEY = 4L;

    private final StringRedisTemplate redisTemplate;
    private final Duration reservationTtl;
    private final int maxOrderRequestsPerSecond;
    private final DefaultRedisScript<Long> reserveScript;
    private final DefaultRedisScript<Long> releaseScript;

    public InventoryService(
            StringRedisTemplate redisTemplate,
            @Value("${hotdeal.reservation.ttl}") Duration reservationTtl,
            @Value("${hotdeal.rate-limit.max-order-requests-per-second}") int maxOrderRequestsPerSecond
    ) {
        this.redisTemplate = redisTemplate;
        this.reservationTtl = reservationTtl;
        this.maxOrderRequestsPerSecond = maxOrderRequestsPerSecond;
        this.reserveScript = new DefaultRedisScript<>(reserveLua(), Long.class);
        this.releaseScript = new DefaultRedisScript<>(releaseLua(), Long.class);
    }

    public Duration reservationTtl() {
        return reservationTtl;
    }

    public void loadDealStock(Long dealId, int availableStock) {
        redisTemplate.opsForValue().set(stockKey(dealId), String.valueOf(availableStock));
        redisTemplate.delete(buyersKey(dealId));
        redisTemplate.delete(requestCountKey(dealId));
    }

    public Long remainingStock(Long dealId) {
        String value = redisTemplate.opsForValue().get(stockKey(dealId));
        return value == null ? null : Long.parseLong(value);
    }

    public long requestCount(Long dealId) {
        String value = redisTemplate.opsForValue().get(requestCountKey(dealId));
        return value == null ? 0L : Long.parseLong(value);
    }

    public void recordOrderAttempt(Long dealId) {
        redisTemplate.opsForValue().increment(requestCountKey(dealId));
    }

    public void enforceUserRateLimit(Long userId) {
        String key = "rate_limit:order:" + userId;
        Long count = redisTemplate.opsForValue().increment(key);
        if (count != null && count == 1L) {
            redisTemplate.expire(key, Duration.ofSeconds(1));
        }
        if (count != null && count > maxOrderRequestsPerSecond) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Too many purchase requests");
        }
    }

    public ReserveResult reserve(Long dealId, Long userId, int quantity, String idempotencyKey) {
        Long result = redisTemplate.execute(
                reserveScript,
                List.of(stockKey(dealId), buyersKey(dealId), idempotencyKey(userId, idempotencyKey)),
                String.valueOf(userId),
                String.valueOf(quantity),
                String.valueOf(Duration.ofMinutes(10).toSeconds())
        );
        if (RESERVED.equals(result)) {
            return ReserveResult.RESERVED;
        }
        if (SOLD_OUT.equals(result)) {
            return ReserveResult.SOLD_OUT;
        }
        if (DUPLICATE_BUYER.equals(result)) {
            return ReserveResult.DUPLICATE_BUYER;
        }
        if (DEAL_NOT_OPEN.equals(result)) {
            return ReserveResult.DEAL_NOT_OPEN;
        }
        if (DUPLICATE_IDEMPOTENCY_KEY.equals(result)) {
            return ReserveResult.DUPLICATE_IDEMPOTENCY_KEY;
        }
        throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected Redis reservation result");
    }

    public void rememberReservation(Long orderId, Long dealId, Long userId, int quantity, Instant reservedUntil) {
        Duration ttl = Duration.between(Instant.now(), reservedUntil);
        if (ttl.isNegative() || ttl.isZero()) {
            ttl = Duration.ofSeconds(1);
        }
        String value = dealId + ":" + userId + ":" + quantity;
        redisTemplate.opsForValue().set(reservationKey(orderId), value, ttl);
    }

    public boolean release(Long orderId, Long dealId, Long userId, int quantity) {
        Long released = redisTemplate.execute(
                releaseScript,
                List.of(stockKey(dealId), buyersKey(dealId), releaseKey(orderId), reservationKey(orderId)),
                String.valueOf(userId),
                String.valueOf(quantity),
                String.valueOf(Duration.ofDays(1).toSeconds())
        );
        return Long.valueOf(1L).equals(released);
    }

    public void compensateFailedReservation(Long dealId, Long userId, int quantity, String idempotencyKey) {
        redisTemplate.opsForValue().increment(stockKey(dealId), quantity);
        redisTemplate.opsForSet().remove(buyersKey(dealId), String.valueOf(userId));
        redisTemplate.delete(idempotencyKey(userId, idempotencyKey));
    }

    private String stockKey(Long dealId) {
        return "deal:" + dealId + ":stock";
    }

    private String buyersKey(Long dealId) {
        return "deal:" + dealId + ":buyers";
    }

    private String requestCountKey(Long dealId) {
        return "deal:" + dealId + ":requests";
    }

    private String reservationKey(Long orderId) {
        return "reservation:" + orderId;
    }

    private String releaseKey(Long orderId) {
        return "release:" + orderId;
    }

    private String idempotencyKey(Long userId, String idempotencyKey) {
        return "idempotency:" + userId + ":" + idempotencyKey;
    }

    private String reserveLua() {
        return """
                local stockKey = KEYS[1]
                local buyersKey = KEYS[2]
                local idempotencyKey = KEYS[3]
                local userId = ARGV[1]
                local quantity = tonumber(ARGV[2])
                local idempotencyTtl = tonumber(ARGV[3])

                if redis.call('EXISTS', idempotencyKey) == 1 then
                    return 4
                end
                if redis.call('SISMEMBER', buyersKey, userId) == 1 then
                    return 2
                end

                local stock = redis.call('GET', stockKey)
                if not stock then
                    return 3
                end
                stock = tonumber(stock)
                if stock < quantity then
                    return 1
                end

                redis.call('DECRBY', stockKey, quantity)
                redis.call('SADD', buyersKey, userId)
                redis.call('SET', idempotencyKey, 'reserved', 'EX', idempotencyTtl)
                return 0
                """;
    }

    private String releaseLua() {
        return """
                local stockKey = KEYS[1]
                local buyersKey = KEYS[2]
                local releaseKey = KEYS[3]
                local reservationKey = KEYS[4]
                local userId = ARGV[1]
                local quantity = tonumber(ARGV[2])
                local releaseTtl = tonumber(ARGV[3])

                local locked = redis.call('SET', releaseKey, '1', 'NX', 'EX', releaseTtl)
                if not locked then
                    return 0
                end

                redis.call('INCRBY', stockKey, quantity)
                redis.call('SREM', buyersKey, userId)
                redis.call('DEL', reservationKey)
                return 1
                """;
    }

    public enum ReserveResult {
        RESERVED,
        SOLD_OUT,
        DUPLICATE_BUYER,
        DEAL_NOT_OPEN,
        DUPLICATE_IDEMPOTENCY_KEY
    }
}
