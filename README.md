# Social API - Spring Boot Microservice

## How to Run
1. Start Docker containers: `docker compose up -d`
2. Run the app: `./gradlew bootRun`
3. API runs on: `http://localhost:8080`

## Endpoints
- `POST /api/posts` - Create a post
- `POST /api/posts/{postId}/comments` - Add a comment
- `POST /api/posts/{postId}/like` - Like a post

## How Thread Safety is Guaranteed (Phase 2)

### Horizontal Cap (Max 100 bot replies)
Redis `INCR` command is atomic by nature. When 200 concurrent
requests hit at the same time, Redis processes each INCR one
at a time internally. The counter is incremented and checked
atomically — if it exceeds 100, it is decremented and the
request is rejected with 429.

### Vertical Cap (Max 20 depth levels)
The depth_level is checked before saving. If depth_level > 20
the request is rejected immediately.

### Cooldown Cap (10 minute bot cooldown)
A Redis key with TTL of 10 minutes is set per bot-human pair.
Redis EXISTS check is atomic — if key exists, request is blocked.

## Tech Stack
- Java 21, Spring Boot 4.0
- PostgreSQL (source of truth)
- Redis (guardrails + notifications)
- Docker