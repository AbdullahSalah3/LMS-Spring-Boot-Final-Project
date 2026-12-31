# Route LMS — LMS service

This repository module contains the Route LMS REST API on port `8080`. The assistant service is intentionally not implemented here.

## Decisions

- The existing Spring Boot `4.2.1` version is retained because it supports Java 21 and exceeds the requested Spring Boot 3.4 baseline.
- The local development profile expects Oracle 23ai Free and Redis from Compose; automated context tests use an isolated H2 database so they can run without Docker.
- The assistant URL and shared key are configured for the future assistant service, but no assistant-service application or model provider is included in this module.
- Cohort start dates are accepted from today onward, and the end date must be strictly after the start date.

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

## Course detail query: lazy-load baseline and fix

The initial detail implementation loaded a course and then lazily selected each of its related collections and instructor. The captured Hibernate output showed four SELECT statements inside the detail-read markers:

```text
Hibernate: select ... from courses ... where c1_0.id=?
Hibernate: select ... from course_tags ... join tags ... where t1_0.course_id=?
Hibernate: select ... from lessons ... where l1_0.course_id=?
Hibernate: select ... from users ... where lu1_0.id=?
```

`CourseRepository.findDetailedById` now uses an `@EntityGraph` for `instructor`, `tags`, and `lessons`. The second captured log contains one SELECT with joins for all three relationships:

```text
Hibernate: select distinct c1_0... from courses c1_0 join users i1_0 on i1_0.id=c1_0.instructor_id left join lessons l1_0 on c1_0.id=l1_0.course_id left join course_tags t1_0 on c1_0.id=t1_0.course_id left join tags t1_1 on t1_1.id=t1_0.tag_id where c1_0.id=?
```