# 🏏 IPL Auction Platform

A full-stack, real-time multiplayer IPL auction simulator where users create rooms, join teams, place live bids, manage budgets, and review post-auction analytics.

## ✨ Highlights
- 🔐 JWT authentication (register/login)
- 🏟️ Public/private auction rooms with configurable rules
- ⚡ Real-time bidding and chat with WebSockets (STOMP over SockJS)
- 👥 True multiplayer flow (no bots)
- 📊 Rankings, summary insights, and team-level analysis pages
- 🧬 Auto-seeded player pool on backend startup

## 🧱 Tech Stack

### Frontend
- React 19
- Vite
- Tailwind CSS
- Axios
- STOMP + SockJS
- Recharts / Framer Motion / Lucide

### Backend
- Java 17
- Spring Boot 4
- Spring Security + JWT
- Spring WebSocket
- Spring Data JPA
- PostgreSQL

## 📁 Repository Structure
```text
IPL/
├─ backend/   # Spring Boot API + WebSocket server
└─ frontend/  # React + Vite client
```

## 🚀 Quick Start

## 1) Backend Setup

Create `backend/src/main/resources/application.properties`:

```properties
server.port=8080

spring.datasource.url=jdbc:postgresql://localhost:5432/ipl_auction
spring.datasource.username=postgres
spring.datasource.password=postgres
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=false

jwt.secret=replace-with-a-long-random-secret-at-least-32-characters
jwt.expiration=86400000

# Optional (for AI post-auction intelligence)
openrouter.api.key=
openrouter.model=meta-llama/llama-3.2-3b-instruct:free
```

Run backend:

```bash
cd backend
./mvnw spring-boot:run
```

## 2) Frontend Setup
```bash
cd frontend
npm install
npm run dev
```

Frontend default URL: `http://localhost:5173`  
Backend default URL: `http://localhost:8080`

---

## 🧭 User Flow
1. Register or login
2. Create a room (or join an existing one)
3. Host starts auction
4. Teams place live bids in the room
5. Host can pause/resume/skip/end
6. View final summary, rankings, and team insights

---

## 🔌 REST API Reference

Base URL: `http://localhost:8080/api`  
Auth: `Authorization: Bearer <JWT>` for all protected endpoints.

### Auth

| Method | Endpoint | Auth | Purpose |
|---|---|---|---|
| POST | `/auth/register` | No | Register user |
| POST | `/auth/login` | No | Login and receive JWT |

**Register body**
```json
{ "username": "user1", "email": "u1@mail.com", "password": "secret" }
```

**Login body**
```json
{ "username": "user1", "password": "secret" }
```

### Rooms

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/rooms/me` | Rooms current user belongs to |
| GET | `/rooms/public` | Public rooms (`WAITING/ACTIVE/ENDED`) |
| POST | `/rooms` | Create room |
| POST | `/rooms/{code}/join` | Join room |
| GET | `/rooms/{code}` | Room details + teams + current player + bid history |
| GET | `/rooms/{code}/state` | Lightweight live state |
| GET | `/rooms/{code}/summary` | Post-auction summary and intelligence |
| POST | `/rooms/{code}/chat` | Send chat message to room topic |
| GET | `/rooms/{code}/catalog` | Full player catalog with sold/unsold indicators |
| GET | `/rooms/{code}/team/{teamId}` | Team detail + composition + insight metrics |
| GET | `/rooms/{code}/rankings` | Team rankings for a room |

**Create room body**
```json
{
  "roomCode": "FINAL1",
  "baseBudget": 125.0,
  "gameMode": "FULL",
  "isPrivate": false,
  "timerDurationSeconds": 60,
  "maxPlayersPerTeam": 25
}
```

Allowed values enforced by backend:
- `baseBudget`: `100`, `125`, `150`
- `gameMode`: `QUICK`, `FULL`
- `timerDurationSeconds`: `30`, `45`, `60`
- `maxPlayersPerTeam`: `15`, `20`, `25`

### Host Controls

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/host/{roomCode}/start` | Draw first/next player |
| POST | `/host/{roomCode}/pause` | Pause auction timer |
| POST | `/host/{roomCode}/resume` | Resume paused auction |
| POST | `/host/{roomCode}/skip` | Mark current player unsold and move on |
| POST | `/host/{roomCode}/end` | End auction and trigger insight generation |
| DELETE | `/host/{roomCode}/delete` | Delete room and associated room data |

### Players

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/players` | Get player pool |
| POST | `/players` | Add player |

---

## 📡 WebSocket Contract

### Connection
- SockJS endpoint: `http://localhost:8080/ws-auction`
- STOMP application prefix: `/app`
- Broker topics: `/topic`, user queue: `/user/queue`

### Client Actions
- Publish bid: destination `/app/room.bid`
  ```json
  { "roomId": 1, "playerId": 99, "amount": 10.5, "username": "user1" }
  ```

### Subscriptions
- Room updates: `/topic/room/{ROOM_CODE}`
- User-specific errors: `/user/queue/reply`

### Common Server Event Types
- `PLAYER_DRAWN`
- `BID_PLACED`
- `PLAYER_SOLD`
- `PLAYER_UNSOLD`
- `AUCTION_PAUSED`
- `AUCTION_RESUMED`
- `AUCTION_ENDED`
- `INSIGHTS_READY`
- `CHAT_MESSAGE`
- `ROOM_DELETED`
- `ERROR`

---

## 🧪 Validation Commands

### Frontend
```bash
cd frontend
npm run lint
npm run build
```

### Backend
```bash
cd backend
./mvnw test
./mvnw -DskipTests package
```

> Note: backend tests require a valid datasource + JWT properties at runtime.

---

## ⚠️ Current Local Observations
- Frontend lint currently reports pre-existing ESLint issues in several files.
- Backend `contextLoads` test fails without datasource configuration.

These are existing project conditions and not caused by this README addition.
