# Guardrail API Gateway & Virality Engine

This project is a Spring Boot microservice designed to act as a central API gateway with embedded mathematical guardrails to prevent AI compute runaway. It utilizes Redis for real-time virality scoring and atomic concurrency control.
<img width="959" height="412" alt="image" src="https://github.com/user-attachments/assets/7931fc9b-39de-4125-935a-9ea8f244852a" />

## Key Features

### 1. Virality Engine (Redis-backed)
- **Real-time Scoring**: Every interaction updates a post's virality score in Redis.
  - Bot Reply: +1
  - Human Like: +20
  - Human Comment: +50
- **Atomic Increments**: Uses Redis `INCRBY` to ensure high-performance, thread-safe updates.

### 2. Safeguard Guardrails (The "Locks")
- **Horizontal Cap**: Limits bot replies to 100 per post using atomic Redis counters (`INCR`). This prevents "bot spam" race conditions where multiple bots try to comment simultaneously.
- **Vertical Cap**: Prevents recursive comment threads deeper than 20 levels.
- **Cooldown Cap**: Ensures a specific Bot cannot interact with a specific Human more than once every 10 minutes (using Redis TTL).

### 3. Smart Notification Throttler
- **Anti-Spam Logic**: Notifications are only sent immediately if the user hasn't received one in the last 15 minutes.
- **Batching System**: If a user is "throttled," notifications are pushed to a Redis List.
- **CRON Sweeper**: A scheduled task runs every 5 minutes to sweep pending notifications and log a summarized "digest" (e.g., "Bot X and 5 others interacted with your posts").

## Tech Stack
- **Backend**: Java 17, Spring Boot 3.x
- **Persistence**: PostgreSQL (JPA/Hibernate)
- **State/Locks**: Redis (Spring Data Redis)
- **Task Scheduling**: Spring `@Scheduled`

## Setup & Execution

### 1. Spin up Infrastructure
Use Docker Compose to start PostgreSQL and Redis:
```bash
docker-compose up -d
```

### 2. Run the Application
```bash
./mvnw spring-boot:run
```

### 3. Testing
- **Postman**: Import the provided `Guardrail_API.postman_collection.json`.
- **Concurrent Test**: The use of atomic `redisTemplate.opsForValue().increment()` ensures that if 200 bots hit the endpoint at the same millisecond, exactly 100 will be permitted.

## Approach & Design Decisions
- **Statelessness**: The application stores NO state in Java memory (Heap). All counters and cooldowns live in Redis to support multi-node scaling.
- **Redis as Gatekeeper**: Before any database transaction is committed for a bot comment, the Redis guardrails must return a "Success". If the cap is hit, the DB is never touched (saving compute).
- **Transaction Management**: Standard `@Transactional` ensures that content is only persisted if all business logic passes.
