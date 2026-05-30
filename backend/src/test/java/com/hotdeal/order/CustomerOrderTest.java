package com.hotdeal.order;

import static org.assertj.core.api.Assertions.assertThat;

import com.hotdeal.deal.Deal;
import com.hotdeal.product.Product;
import com.hotdeal.user.UserAccount;
import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class CustomerOrderTest {
    @Test
    void pendingOrderCanMoveToPaid() {
        Product product = new Product("load-test product", "description", BigDecimal.valueOf(1290000));
        Deal deal = new Deal(product, BigDecimal.valueOf(990000), 100, Instant.now(), Instant.now().plusSeconds(3600));
        UserAccount user = new UserAccount("buyer@test.local", "buyer");
        CustomerOrder order = new CustomerOrder(
                user,
                deal,
                1,
                BigDecimal.valueOf(990000),
                "idem-1",
                Instant.now().plusSeconds(300)
        );

        order.markPaid();

        assertThat(order.getStatus()).isEqualTo(OrderStatus.PAID);
    }

    @Test
    void pendingOrderCanMoveToFailureStates() {
        Product product = new Product("load-test product", "description", BigDecimal.valueOf(1290000));
        Deal deal = new Deal(product, BigDecimal.valueOf(990000), 100, Instant.now(), Instant.now().plusSeconds(3600));
        UserAccount user = new UserAccount("buyer@test.local", "buyer");
        CustomerOrder order = new CustomerOrder(
                user,
                deal,
                1,
                BigDecimal.valueOf(990000),
                "idem-2",
                Instant.now().plusSeconds(300)
        );

        order.markPaymentFailed();

        assertThat(order.getStatus()).isEqualTo(OrderStatus.PAYMENT_FAILED);
    }
}
