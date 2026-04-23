# Health Monitor

A real-time application health monitoring dashboard that pings registered URLs, tracks status history, and displays a live event log.

## Features

- Register any HTTP URL for monitoring
- Automatic health checks every 60 seconds via Spring `@Scheduled`
- Manual "Check Now" per service or "Check All"
- Status classification: UP / DEGRADED (>2s response) / DOWN
- Full event history log with response times
- Summary bar with UP/DOWN/DEGRADED/UNKNOWN counts
- Spring Boot Actuator endpoints exposed
- Dark terminal-inspired dashboard UI with auto-refresh every 30s

## Tech Stack

- **Backend:** Spring Boot 3.2, Spring Data JPA, Spring Actuator, Spring Scheduling
- **Database:** H2 (in-memory)
- **Frontend:** Vanilla JS

## Running Locally

```bash
./mvnw spring-boot:run
```

Open [http://localhost:8085](http://localhost:8085)

## Running with Docker

```bash
docker-compose up --build
```

## API Endpoints

| Method | Path | Description |
|--------|------|-------------|
| GET | /api/monitor/services | List all monitored services |
| POST | /api/monitor/services | Add a service (triggers immediate check) |
| DELETE | /api/monitor/services/{id} | Remove a service |
| POST | /api/monitor/services/{id}/check | Trigger a manual health check |
| GET | /api/monitor/events | Get recent events (?serviceId=) |
| GET | /api/monitor/summary | Get status counts summary |
| GET | /actuator/health | Spring Boot health endpoint |
| GET | /actuator/metrics | JVM and system metrics |
