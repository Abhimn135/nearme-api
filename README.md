# nearme-api

Java 17 Spring Boot backend for **NearMe** featuring:
- PostgreSQL + PostGIS nearby profile search (`ST_DWithin` + `GIST` index)
- Stateless JWT authentication (REST + STOMP WebSocket `CONNECT` header)
- Real-time direct chat via Spring WebSocket STOMP (`/ws`)
- Render-ready multi-stage `Dockerfile`

## Prerequisites
- **JDK 17** (already installed locally)
- **PostgreSQL 16+ with PostGIS** (or Docker to run `docker-compose.yml`)

## Run Locally
1. Start PostGIS (with Docker):
   ```powershell
   docker compose up -d
   ```
   Or point `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, and `SPRING_DATASOURCE_PASSWORD` to any PostgreSQL + PostGIS database (e.g. Neon, Supabase, Render).
2. Copy `.env.example` values into your shell environment (optional — sensible local defaults are in `application.yml`).
3. Start the server using the bundled Maven wrapper:
   ```powershell
   .\mvnw.cmd spring-boot:run
   ```
   On macOS/Linux: `./mvnw spring-boot:run`

## API Endpoints
- `GET  /api/health` — Public health check (for Render)
- `POST /api/auth/register` — Register user & profile, returns JWT
- `POST /api/auth/login` — Authenticate, returns JWT
- `GET  /api/profiles/me` — Fetch current user's profile
- `PUT  /api/profiles/me` — Update display name, bio, avatar URL
- `PUT  /api/profiles/me/location` — Save coordinates (`geography(Point, 4326)`)
- `GET  /api/profiles/nearby?lat=&lng=&radiusMeters=5000&limit=50` — PostGIS `ST_DWithin` search
- `GET  /api/messages/{peerProfileId}?limit=50` — Conversation history

## WebSocket (STOMP)
- Endpoint: `ws://localhost:8080/ws`
- Connect header: `Authorization: Bearer <jwt>`
- Publish message: `/app/chat.send` (`{ "recipientProfileId": "<uuid>", "content": "Hi!" }`)
- Subscribe incoming messages: `/user/queue/messages`
- Subscribe presence updates: `/topic/presence`

## Deploy on Render
1. Push this directory to a Git repository.
2. Create a **Web Service** on Render using **Docker** runtime pointing to `Dockerfile`.
3. Set environment variables: `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, `JWT_SECRET`, and `CORS_ALLOWED_ORIGINS`.
4. Configure health check path to `/api/health`.
