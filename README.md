# Route LMS — LMS service

This repository module contains the Route LMS REST API on port `8080`. The assistant service is intentionally not implemented here.

## Decisions

- The existing Spring Boot `4.2.1` version is retained because it supports Java 21 and exceeds the requested Spring Boot 3.4 baseline.
- The local development profile expects Oracle 23ai Free and Redis from Compose; automated context tests use an isolated H2 database so they can run without Docker.
- The assistant URL and shared key are configured for the future assistant service, but no assistant-service application or model provider is included in this module.

## Local persistence foundation

Copy `.env.example` to `.env`, change the local passwords, and start Oracle and Redis with `docker compose up -d`. The Oracle schema is initialized from `src/main/resources/schema.sql` and Hibernate validates it rather than creating tables. Dev seeding runs only with the `dev` profile and only while the user table is empty; seeded users share the development password `RouteLms2026`.

Run the test suite with `./mvnw test` (or `mvnw.cmd test` on Windows). Swagger UI is served at `/swagger-ui.html` after the service starts.

## Architecture

```mermaid
flowchart LR
  Client --> API[Spring Boot LMS API :8080]
  API --> Oracle[(Oracle 23ai Free)]
  API --> Redis[(Redis cache)]
  API -. optional internal HTTP .-> Assistant[assistant-service, separate module]
```

See [the ERD](docs/erd.md) for the persistence relationships.