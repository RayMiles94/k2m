# Kafka + Spring Cloud (Eureka + Gateway) + MariaDB — 3 microservices

Targets **OpenJDK 25**, Spring Boot 3.5.x, Spring Cloud 2025.0.x.

> **Zuul is not used.** Netflix Zuul 1 only works with Spring Boot 2.x / Java 8-17 and was
> removed from Spring Cloud. This project uses its official replacement, **Spring Cloud Gateway**,
> which plays the same role (single entry point, routing through Eureka).

## Architecture

```
Angular (4200) -> api-gateway (8080) -> order-service (8081) -> MariaDB orders_db
                                      |
                                      v  Kafka topic "orders" (3 partitions)
                          +-----------+-------------+
                          v                         v
              inventory-service (8082)    notification-service (8083)
              group: inventory-group      group: notification-group
              -> MariaDB inventory_db     -> logs a confirmation

eureka-server (8761): every service registers here
```

| Module | Port | Role |
|---|---|---|
| frontend (Angular 22) | 4200 | Web UI: place orders, watch them go Pending -> Reserved |
| eureka-server | 8761 | Service discovery |
| api-gateway | 8080 | Entry point, routes `/orders/**` and `/reservations/**`, CORS for the frontend |
| order-service | 8081 | `POST/GET /orders`, saves to MariaDB, publishes event to Kafka |
| inventory-service | 8082 | Consumes events, stores a reservation in MariaDB (idempotent) |
| notification-service | 8083 | Consumes the same events (other consumer group) |

## Prerequisites

- **Node.js 20.19+ / 22 LTS** and npm (for the Angular frontend)
- **OpenJDK 25** (`java -version` must show 25)
- **Maven 3.9+** (`mvn -version`, must run on Java 25)
- **Docker** with Docker Compose v2
- Free ports: 3306, 9092, 8080-8083, 8761

## Setup

### 1. Start MariaDB and Kafka

```bash
docker compose up -d
docker compose ps        # wait until both show "healthy"
```

This creates `orders_db` and `inventory_db` and the user `demo` / `demopass`
(see `docker/mariadb/init/01-init.sql`). Kafka runs in KRaft mode (no Zookeeper).

### 2. Build

```bash
mvn clean package -DskipTests
```

### 3. Start the applications

**Option A - one script (Linux/macOS/Git Bash):**

```bash
./scripts/start-all.sh      # logs in ./logs/*.log
./scripts/stop-all.sh       # stop them
```

**Option B - one terminal per app, in this order:**

```bash
java -jar eureka-server/target/eureka-server-1.0.0.jar
java -jar order-service/target/order-service-1.0.0.jar
java -jar inventory-service/target/inventory-service-1.0.0.jar
java -jar notification-service/target/notification-service-1.0.0.jar
java -jar api-gateway/target/api-gateway-1.0.0.jar
```

Check http://localhost:8761: you should see 4 registered instances
(ORDER-SERVICE, INVENTORY-SERVICE, NOTIFICATION-SERVICE, API-GATEWAY).

### 4. Start the Angular frontend

```bash
./scripts/start-frontend.sh          # or: cd frontend && npm install && npm start
```

Open **http://localhost:4200**, place an order, and watch the table: the order first shows
**Pending**, then turns **Reserved** after inventory-service consumed the Kafka event
(the page refreshes every 3 s).

The gateway URL is set in `frontend/src/app/api.config.ts` (default `http://localhost:8080`).
The gateway only allows CORS requests from `http://localhost:4200` (see `api-gateway/src/main/resources/application.yml`).

Optional, run the frontend as a container (nginx, also on port 4200):

```bash
docker compose --profile frontend up -d --build frontend
```

### 5. Test from the command line

```bash
./scripts/test-order.sh
# or
curl -X POST http://localhost:8080/orders \
  -H "Content-Type: application/json" \
  -d '{"product":"Laptop","quantity":2}'
```

Expected:

- Response `202` with `{"orderId":1,"product":"Laptop","quantity":2}`
- `logs/inventory-service.log`: `[INVENTORY] Reserved 2 x Laptop for order 1`
- `logs/notification-service.log`: `[NOTIFICATION] Confirmation sent for order 1 ...`

Read the data:

```bash
curl http://localhost:8080/orders              # through the gateway (MariaDB orders_db)
curl http://localhost:8080/reservations        # through the gateway (inventory-service, inventory_db)
```

Inspect the database and the topic:

```bash
docker exec -it demo-mariadb mariadb -udemo -pdemopass orders_db -e "SELECT * FROM orders;"

docker exec -it demo-kafka /opt/kafka/bin/kafka-console-consumer.sh \
  --bootstrap-server localhost:9092 --topic orders --from-beginning
```

### 6. Stop everything

```bash
./scripts/stop-all.sh
docker compose down          # add -v to also delete the DB and Kafka data
```

## Key concepts shown in the code

- **Consumer groups**: inventory and notification use different `groupId`s, so each gets every message.
  Run two instances of inventory-service and they share the 3 partitions instead.
- **Message key** = order id, so events for one order keep their order inside a partition.
- **No shared class**: each service has its own `OrderCreatedEvent` record. The producer does not send
  type headers (`spring.json.add.type.headers: false`) and consumers deserialize to their own type
  (`spring.json.value.default.type`), so services only share the JSON contract.
- **Idempotent consumer** (inventory): Kafka delivers at-least-once, so duplicates are skipped.
- **Database per service**: `orders_db` and `inventory_db`, no cross-service SQL.

## Troubleshooting

| Problem | Fix |
|---|---|
| `release version 25 not supported` | Maven is running on an older JDK. Set `JAVA_HOME` to JDK 25. |
| Spring Boot / Spring Cloud version not found | Bump `spring-boot-starter-parent` and `spring-cloud.version` in the root `pom.xml` to the latest 3.5.x / 2025.0.x. |
| Gateway returns 503 "Unable to find instance" | Wait ~30 s for Eureka registration, then retry. |
| Order saved but nothing consumed | Check `docker compose ps` for Kafka, and `logs/*.log`. |
| `Access denied` on MariaDB | The init script only runs on an empty volume: `docker compose down -v && docker compose up -d`. |
| Browser shows "Gateway offline" | Start the gateway and wait for Eureka registration. A CORS error in the console means the frontend is not on `http://localhost:4200`. |
| Port already in use | Change `server.port` in the service's `application.yml`. |

## Next steps

- Dead-letter topic (`DefaultErrorHandler` + `DeadLetterPublishingRecoverer`)
- Transactional outbox in order-service (DB write and Kafka send are not atomic here)
- Dockerfiles for the Spring services too, so the whole stack runs from `docker-compose.yml`
