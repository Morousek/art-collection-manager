# Art Collection Manager

Bachelor's thesis project: a web application for managing private and gallery art collections.

The application supports collection hierarchies, custom item attributes, item photos, documents, authors, groups, loans and organization-based multi-tenancy.

## Contents

- [Tech Stack](#tech-stack)
- [Local Development](#local-development)
- [Run the Whole Application in Docker](#run-the-whole-application-in-docker)
- [Useful Docker Commands](#useful-docker-commands)
- [Tests and Checks](#tests-and-checks)
- [Configuration](#configuration)
- [Deployment](#deployment)
- [CI/CD](#cicd)

## Tech Stack

- Backend: Java 21, Spring Boot, Gradle, PostgreSQL, Flyway, JJWT, AWS S3 SDK
- Frontend: React, TypeScript, Vite, Tailwind CSS, TanStack Query, Radix UI
- Infrastructure: Docker Compose, Nginx, Certbot, MinIO, MailDev

## Local Development

Local development does not require a `.env` file. The development compose file and the Spring `dev` profile contain local defaults for PostgreSQL, MinIO and MailDev.

### Start Local Infrastructure

Use this mode when running the backend and frontend manually from the IDE or terminal.

```bash
docker compose -f docker-compose.dev.yml up -d
```

This starts:

- PostgreSQL on `localhost:5433`
- MinIO S3 API on `localhost:9000`
- MinIO console on `localhost:9001`
- MailDev SMTP on `localhost:1025`
- MailDev web UI on `localhost:1080`

The MinIO bucket `art-collection` is created automatically by the `minio-init` service.

### Run the Backend Manually

Run the Spring Boot application with the `dev` profile enabled.

From IntelliJ IDEA, set the active profile to:

```text
dev
```

Or run it from the terminal:

```bash
cd backend/art-collection-manager
SPRING_PROFILES_ACTIVE=dev ./gradlew bootRun
```

The backend API is available at:

```text
http://localhost:8080/api/v1
```

Swagger UI is available at:

```text
http://localhost:8080/api/v1/docs
```

### Run the Frontend Manually

```bash
cd frontend
npm install
npm run dev
```

The frontend is available at:

```text
http://localhost:5173
```

## Run the Whole Application in Docker

To run PostgreSQL, MinIO, MailDev, backend and frontend in Docker:

```bash
docker compose -f docker-compose.dev.yml --profile app up --build
```

The frontend is available at:

```text
http://localhost:5173
```

The backend is available at:

```text
http://localhost:8080/api/v1
```

The `--build` option rebuilds the local backend and frontend images before starting the containers.

## Useful Docker Commands

Show running development services:

```bash
docker compose -f docker-compose.dev.yml ps
```

Follow backend logs:

```bash
docker compose -f docker-compose.dev.yml logs -f backend
```

Stop local services:

```bash
docker compose -f docker-compose.dev.yml down
```

Remove local containers and volumes:

```bash
docker compose -f docker-compose.dev.yml down -v
```

Warning: `down -v` removes local PostgreSQL and MinIO data stored in Docker volumes.

## Tests and Checks

Run backend tests:

```bash
cd backend/art-collection-manager
./gradlew test
```

Generate the backend JaCoCo report:

```bash
cd backend/art-collection-manager
./gradlew jacocoTestReport
```

Build and type-check the frontend:

```bash
cd frontend
npm run build
```

Run the frontend linter:

```bash
cd frontend
npm run lint
```

## Configuration

The project uses two main runtime modes:

- Development uses `docker-compose.dev.yml` and the Spring `dev` profile.
- Production uses `docker-compose.yml` and values supplied through `.env`.

The `.env` file is intentionally not committed. Use `.env.example` as a template for production or server deployment configuration.

Important production values include:

- database credentials
- JWT secret
- allowed frontend origins
- public base URL
- SMTP configuration
- S3-compatible storage credentials
- Docker image names

## Deployment

Production deployment is handled with Docker Compose. The backend container is reachable only from the internal Docker network. Nginx serves the built frontend and proxies `/api/` requests to the backend.

The server runs a shared [Traefik](https://traefik.io/) reverse proxy (outside this repository, in `~/traefik` on the server) that terminates HTTPS and manages Let's Encrypt certificates for all applications on the host. This app's `nginx` service joins the external `web` Docker network and is routed to via Traefik labels in `docker-compose.yml` — it only needs to speak plain HTTP on port 80.

## CI/CD

The GitLab CI/CD pipeline:

- runs backend tests against PostgreSQL
- type-checks the frontend
- builds the backend JAR
- builds the frontend production bundle
- packages backend and nginx/frontend Docker images
- deploys the application to the server over SSH
