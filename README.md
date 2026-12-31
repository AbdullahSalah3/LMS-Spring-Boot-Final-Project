# Route LMS — LMS service

This repository module contains the Route LMS REST API on port `8080`. The assistant service is intentionally not implemented here.

## Decisions

- The existing Spring Boot `4.2.1` version is retained because it supports Java 21 and exceeds the requested Spring Boot 3.4 baseline.
- The local development profile expects Oracle 23ai Free and Redis from Compose; automated context tests use an isolated H2 database so they can run without Docker.
- The assistant URL and shared key are configured for the future assistant service, but no assistant-service application or model provider is included in this module.
- Cohort start dates are accepted from today onward, and the end date must be strictly after the start date.

## Local persistence foundation

Copy `.env.example` to `.env`, change the local passwords, and start Oracle, Redis, and the LMS service with `docker compose -f docker-compose.yml up --build -d`. The Oracle schema is initialized from `src/main/resources/schema.sql` and Hibernate validates it rather than creating tables. Dev seeding runs only with the `dev` profile and only while the user table is empty; seeded users share the development password `RouteLms2026`.

Run the test suite with `bash ./mvnw test` in CI or `.\mvnw.cmd test` on Windows. Swagger UI is served at `/swagger-ui.html` after the service starts.

## Architecture

```mermaid
flowchart LR
  Client --> API[Spring Boot LMS API :8080]
  API --> Oracle[(Oracle 23ai Free)]
  API --> Redis[(Redis cache)]
  API -. optional internal HTTP .-> Assistant[assistant-service, separate module]
```

![Route LMS ERD](docs/erd.png)

The Mermaid source for the relationships is in [docs/erd.md](docs/erd.md).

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

## Setup and configuration

Requirements: Java 21, Docker Compose, and Maven (the wrapper is included). Copy `.env.example` to `.env`, replace every placeholder secret, and run `docker compose up --build -d`. This starts Oracle 23ai Free, Redis, and the LMS service on port `8080`; Compose waits for Oracle and Redis health checks before starting the API. The runtime image is multi-stage and runs as the non-root `lms` user. The Compose file leaves a comment for a future assistant-service module but does not build it.

To run the service directly on the host, start only its dependencies with `docker compose -f docker-compose.yml up -d oracle redis`, set `DB_URL` to use `localhost`, and run `.\mvnw.cmd spring-boot:run` from PowerShell. The default profile is `dev`; the `prod` profile disables SQL logging and requires its database, Redis, JWT, CORS, and assistant settings from the environment. Schema initialization is always enabled and Hibernate uses `ddl-auto=validate`.

| Environment variable | Purpose | Example/default |
| --- | --- | --- |
| `DB_URL` | Oracle JDBC URL | `jdbc:oracle:thin:@oracle:1521/FREEPDB1` in Compose |
| `DB_USERNAME`, `DB_PASSWORD` | Oracle credentials | `lms`, set a local password |
| `JWT_SECRET` | HMAC signing secret | At least 32 random characters |
| `REDIS_HOST`, `REDIS_PORT` | Redis cache connection | `redis`, `6379` in Compose |
| `ACCESS_TOKEN_TTL`, `REFRESH_TOKEN_TTL` | Token lifetimes | `15m`, `7d` |
| `CORS_ORIGIN` | Single permitted browser origin | `http://localhost:3000` |
| `ASSISTANT_URL`, `INTERNAL_ASSISTANT_KEY` | Future assistant service address and shared key | `http://assistant-service:8081` |
| `ASSISTANT_RATE_LIMIT`, `ASSISTANT_RATE_WINDOW` | Per-student lesson-question budget | `10`, `1h` |
| `ASSISTANT_TIMEOUT` | Per-call assistant timeout | `20s` |

Dev seeding runs only when `dev` is active and the database has no users. It creates one admin, two instructors, five students, three published courses with three lessons each, and one open cohort. Seed accounts share `RouteLms2026`; change the local development database before exposing it to anyone else.

## API endpoints

All paths below are prefixed with `/api/v1`. “Owner” means the associated course instructor or enrollment student; IDs and related data are checked in services, not trusted from request bodies.

| Method | Path | Role | Description |
| --- | --- | --- | --- |
| `POST` | `/auth/register` | Public | Register a student |
| `POST` | `/auth/login` | Public | Authenticate and issue access/refresh tokens |
| `POST` | `/auth/refresh` | Public | Exchange a valid refresh token for an access token |
| `POST` | `/auth/logout` | Authenticated | Revoke the caller’s refresh token |
| `GET` | `/users/me` | Authenticated | Return the current user without password data |
| `POST` | `/admin/users` | Admin | Create an instructor account |
| `POST` | `/courses` | Instructor, Admin | Create a draft course and resolve tags by name |
| `PUT` | `/courses/{id}` | Course owner, Admin | Update an unarchived course |
| `POST` | `/courses/{id}/lessons` | Course owner, Admin | Add a lesson with a unique course order index |
| `PATCH` | `/courses/{id}/publish` | Course owner, Admin | Publish a draft course with lessons |
| `PATCH` | `/courses/{id}/archive` | Course owner, Admin | Archive a published course |
| `GET` | `/courses` | Authenticated | Page published courses; supports `q`, `level`, `tag`, `page`, `size`, `sort` |
| `GET` | `/courses/{id}` | Authenticated | Read course detail, instructor, tags, and ordered lessons |
| `POST` | `/admin/cohorts` | Admin | Create a cohort for a published course |
| `PATCH` | `/admin/cohorts/{id}/status` | Admin | Start or cancel a cohort through allowed transitions |
| `POST` | `/cohorts/{id}/enrollments` | Student | Enroll after ordered availability, duplicate, prerequisite, and capacity checks |
| `DELETE` | `/enrollments/{id}` | Enrollment owner | Withdraw before cohort completion |
| `GET` | `/enrollments/me` | Student | List enrollments with lesson-completion percentage |
| `GET` | `/admin/cohorts/{id}/enrollments` | Admin, Course instructor | Page a cohort’s enrollments |
| `POST` | `/enrollments/{id}/lessons/{lessonId}/complete` | Enrollment owner | Mark an in-course lesson complete idempotently |
| `POST` | `/cohorts/{id}/assignments` | Course instructor | Create a cohort assignment and late policy |
| `POST` | `/assignments/{id}/submissions` | Active student | Submit once per assignment |
| `PUT` | `/submissions/{id}/grade` | Course instructor | Grade a submission and apply its late strategy |
| `GET` | `/submissions/{id}` | Author, Course instructor, Admin | Read a submission; unrelated users receive `404` |
| `POST` | `/admin/cohorts/{id}/close` | Admin | Grade active learners and issue passing certificates |
| `GET` | `/certificates/verify/{code}` | Public | Verify a certificate code |
| `GET` | `/cohorts/{id}/leaderboard` | Cohort student, Instructor, Admin | Return the top ten, grade-descending/name-ascending |
| `GET` | `/admin/reports/cohorts?minEnrollments=5` | Admin | Filter cohort report view by enrollment count |
| `POST` | `/lessons/{id}/ask` | Enrolled student | Ask the assistant about a lesson (10 requests/student/hour) |
| `POST` | `/assignments/{id}/ai-feedback` | Course instructor | Draft feedback for each ungraded submission |

## Security and SQL safety

CSRF protection is disabled because authentication uses stateless bearer tokens in the `Authorization` header, not browser cookies. Browsers do not attach these tokens automatically to cross-site form requests, so they are not ambient credentials.

Concatenating user input into SQL changes the SQL program itself; for example, `"... WHERE title = '" + q + "'"` can let a quote or injected predicate alter the filter. `CohortReportDao` instead sends the minimum count through a `?` placeholder to `JdbcTemplate`, so input remains a bound value and cannot become SQL syntax.

Course details are cached in Redis for ten minutes because the detail response joins instructor, tags, and lessons and is expensive to load repeatedly; course mutations evict those entries. The filtered course list is not cached because its query space grows across text, level, tag, page, size, and sorting combinations, making it high-cardinality and more prone to stale page results.

If the assistant is down or times out, a lesson question returns `503 ASSISTANT_UNAVAILABLE`. Batch feedback drafts continue independently and return total/succeeded/failed counts; failed drafts are not persisted.

## Validation and API clients

Run all tests with `.\mvnw.cmd verify` (PowerShell) or `bash ./mvnw --batch-mode verify` (CI). The unit and MVC suite runs without Docker; `LmsJourneyIntegrationTest` uses Oracle and Redis Testcontainers and is skipped when no Docker daemon is available. The integration journey covers registration, enrollment, lesson completion, submission, grading, cohort close, and certificate verification with the assistant client mocked.

Import `postman/route-lms.postman_collection.json` and `postman/route-lms.postman_environment.json` into Postman. The login requests save access tokens automatically; use the setup requests to capture the course, cohort, lesson, assignment, enrollment, and submission IDs required by later requests. Cloud deployment and bonus tasks are out of scope.