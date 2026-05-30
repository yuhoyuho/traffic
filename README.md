# Hot Deal Payment Traffic MVP

Java Spring, React, PostgreSQL, Redis, Kafka로 구현한 핫딜 결제 트래픽 처리 포트폴리오 프로젝트입니다.

## 핵심 목표

- Redis Lua script로 재고 차감, 중복 구매 방지, idempotency key 기록을 원자적으로 처리합니다.
- 주문 API는 `PENDING_PAYMENT` 주문과 재고 선점만 빠르게 처리하고, 결제는 Kafka consumer가 비동기로 진행합니다.
- PostgreSQL은 주문/결제/예약/이벤트 원장 역할을 맡고, Redis는 순간 트래픽 경합을 흡수합니다.
- k6로 재고보다 많은 요청을 보내도 `PAID + PENDING_PAYMENT` 수가 재고를 넘지 않는지 검증합니다.

## Architecture

```mermaid
flowchart LR
  React[React Dashboard] --> API[Spring Boot API]
  API --> Redis[(Redis)]
  API --> Postgres[(PostgreSQL)]
  API --> Kafka[(Kafka)]
  Kafka --> Router[order.created consumer]
  Router --> Kafka
  Kafka --> Simulator[payment.requested consumer]
  Simulator --> Kafka
  Kafka --> Result[payment.completed consumer]
  Result --> Postgres
  Result --> Kafka
  Kafka --> Release[inventory.release consumer]
  Release --> Redis
```

## API

- `POST /api/users`, `GET /api/users/{userId}`, `GET /api/users/{userId}/orders`
- `POST /api/admin/products`, `GET /api/products`, `GET /api/products/{productId}`
- `POST /api/admin/deals`, `POST /api/admin/deals/{dealId}/open`, `GET /api/deals`, `GET /api/deals/{dealId}`
- `POST /api/deals/{dealId}/orders`, `GET /api/orders/{orderId}`, `POST /api/orders/{orderId}/cancel`
- `POST /api/payments/{orderId}/simulate`, `GET /api/payments/{paymentId}`
- `GET /api/admin/deals/{dealId}/metrics`, `GET /api/admin/events`

## Run

```bash
docker compose up --build
```

- Frontend: http://localhost:3000
- Backend: http://localhost:8080
- PostgreSQL: localhost:5432
- Redis: localhost:6379
- Kafka host bootstrap: localhost:9094

로컬에서 backend만 직접 실행하려면 인프라는 Docker Compose로 띄운 뒤 아래 환경 변수를 사용합니다.

```bash
cd backend
SPRING_KAFKA_BOOTSTRAP_SERVERS=localhost:9094 ./gradlew bootRun
```

프론트엔드 개발 서버:

```bash
cd frontend
npm install
npm run dev
```

## Load Test

```bash
k6 run scripts/k6-hotdeal.js
```

주요 환경 변수:

- `API_BASE_URL`: 기본값 `http://localhost:8080`
- `USERS`: 생성할 사용자 수, 기본값 `1000`
- `STOCK`: 핫딜 재고, 기본값 `100`
- `RATE`: 초당 요청 수, 기본값 `300`
- `DURATION`: 부하 지속 시간, 기본값 `1m`

## Data Model

- `users`: 테스트 사용자
- `products`: 상품
- `deals`: 핫딜과 총 재고, 판매 확정 수량
- `orders`: 주문 원장과 상태 전이
- `payments`: 결제 시뮬레이션 결과
- `inventory_reservations`: Redis 선점에 대응되는 DB 예약 원장
- `outbox_events`: Kafka 발행 원장
- `event_process_logs`: consumer 처리 로그와 멱등 처리 추적

## Redis Keys

- `deal:{dealId}:stock`: 남은 재고 counter
- `deal:{dealId}:buyers`: 구매 참여 user set
- `reservation:{orderId}`: 선점 TTL
- `idempotency:{userId}:{key}`: 중복 요청 방지
- `rate_limit:order:{userId}`: 사용자 단위 초단기 rate limit
- `release:{orderId}`: 재고 복구 멱등성 guard

## Verification Targets

- 재고 100개, 요청 1,000개 상황에서도 Redis 재고 선점이 초과 판매를 막아야 합니다.
- 같은 사용자의 같은 딜 중복 구매는 하나의 주문만 허용됩니다.
- 결제 실패, 주문 취소, 예약 만료 시 Redis 재고가 한 번만 복구되어야 합니다.
- `GET /api/admin/events`에서 Kafka consumer 처리 흐름을 확인할 수 있어야 합니다.
