# Montaj – Microservices (Running Project)

**Course:** Advanced Software Engineering (ICTS 6302) – Islamic University of Gaza
**Student:** Ahmed H. Ayesh (120242924) – **Teacher:** Dr. Abdelkareem Alashqar – December 2026

**Project video:** https://youtu.be/-TRnSjdx4vg
**Project document (PDF):** [`docs/Montaj_Running_Project.pdf`](docs/Montaj_Running_Project.pdf)

Montaj is a stage-based video production and approval system for freelance video providers and their clients.
The client opens the provider's order link, chooses the service (motion graphics, video editing, or AI product video),
fills a short guided brief and follows every stage with review, approval and a limited number of revisions.
The new feature of this phase is **AI montage templates**: a template is extracted from a reference video, asks the
client only what he knows, checks that every question is answered, and builds a structured **Edit Spec** that an AI agent executes.

![Architecture](docs/architecture.svg)

## Components

| Component | Port | Role |
|---|---|---|
| `api-gateway` | 8080 | Single entry point; routes `/api/orders/**`, `/api/stages/**`, `/api/templates/**`, `/api/edit-jobs/**` and the web interface; Circuit Breaker with fallback per route |
| `discovery-server` | 8761 | Eureka registry (dashboard: http://localhost:8761) |
| `config-server` | 8888 | Central configuration, read from the `config-repo` folder |
| `order-service` | 8081 | Orders and briefs – own PostgreSQL database `order_db` |
| `stage-service` | 8082 | Stages, approvals and revision rounds – own database `stage_db`; reads orders from Order Service via REST |
| `ai-montage-service` | 8083 | Montage templates and AI edit jobs – own database `montage_db`; reads orders from Order Service via REST and builds the Edit Spec |
| `web-ui` | – | Arabic web interface (HTML/CSS/JS on nginx), opened through the gateway |

Each microservice owns its data (database per service). Services only keep the `orderId` of an order and read it
through `GET /api/orders/{id}` (domain coupling only; no shared database).

## Run with Docker Desktop

Requirements: Docker Desktop only (Java and Maven run inside Docker).

```bash
docker compose up -d --build     # build and start everything (first time takes a few minutes)
docker compose ps                # all containers should be running / healthy
# open the app:  http://localhost:8080      Eureka dashboard:  http://localhost:8761
# client order link:  http://localhost:8080/#/link/yousef
./demo.sh                        # (optional) send demo requests from the terminal
docker compose stop ai-montage-service   # failure test: the gateway answers with a clear message
docker compose start ai-montage-service
docker compose down              # stop everything
```

On macOS you can also double-click `run-montaj.command`.

## REST API (through the gateway, http://localhost:8080)

| Method | URI | Description |
|---|---|---|
| POST | `/api/orders` | Create an order (brief validated: required fields, positive duration, future deadline) |
| GET | `/api/orders` | Read all orders |
| GET | `/api/orders/{id}` | Read one order |
| GET | `/api/orders/track/{token}` | Read an order by the client's tracking link |
| POST | `/api/stages` | Create a stage (checks the order in Order Service first) |
| GET | `/api/stages?orderId={id}` | Read the stages of an order |
| GET | `/api/stages/{id}` | Read one stage |
| GET | `/api/stages/{id}/details` | Read a stage with its order details (from Order Service) |
| PUT | `/api/stages/{id}/status` | `IN_REVIEW`, `APPROVED`, or `IN_PROGRESS` (revision – uses one of the 2 rounds) |
| GET | `/api/templates` | Montage templates (optional `?genre=HUMANITARIAN`) |
| GET | `/api/templates/{id}` | Read one template |
| POST | `/api/edit-jobs` | Create an AI edit job: checks the order (REST), the template, that every template question is answered and, for custom / AI-video templates, the reference video; then builds the Edit Spec |
| GET | `/api/edit-jobs?orderId={id}` | Edit jobs of an order |
| GET | `/api/edit-jobs/{id}/spec` | The Edit Spec (JSON input of the AI executor) |
| PUT | `/api/edit-jobs/{id}/status` | `IN_EDITING`, `DELIVERED` (needs `resultUrl`) or back to `SPEC_READY` |

## Tests

`ai-montage-service` has JUnit 5 + Mockito tests (`EditJobServiceTest`, `EditJobLifecycleTest`): missing answers,
inactive order, complete brief, custom reference video, AI video from an analysed reference, and the edit-job state machine.

```bash
cd ai-montage-service && mvn test
```

## Technologies

Java 21, Spring Boot 3.5, Spring Cloud 2025.0 (Netflix Eureka, Config Server, Gateway, Resilience4j Circuit Breaker),
Spring Data JPA, Bean Validation, PostgreSQL 17, JUnit 5, Mockito, Docker Compose.
