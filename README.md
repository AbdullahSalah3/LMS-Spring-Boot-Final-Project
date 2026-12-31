# Route LMS — monorepo

This repository contains two Spring Boot services: `lms-service` (REST API on port `8080`) and `assistant-service` (internal AI API on port `8081`). Oracle 23ai Free and Redis provide LMS persistence and caching; Compose keeps the assistant port inside the Docker network.

## Decisions

- The existing Spring Boot `4.2.1` version is retained because it supports Java 21 and exceeds the requested Spring Boot 3.4 baseline.
- The local development profile expects Oracle 23ai Free and Redis from Compose; automated context tests use an isolated H2 database so they can run without Docker.
- The assistant defaults to Spring AI Google GenAI (`google-genai`); OpenAI is also configured as a selectable provider. A blank local AI key keeps the assistant healthy but requests return `503` until a real key is added.
- Cohort start dates are accepted from today onward, and the end date must be strictly after the start date.

## Local persistence foundation

Copy `.env.example` to `.env` once, then start the whole stack with `docker compose up --build -d`. The Oracle schema is initialized from `lms-service/src/main/resources/schema.sql` and Hibernate validates it rather than creating tables. Dev seeding runs only with the `dev` profile and only while the user table is empty; seeded users share the development password `RouteLms2026`.

The LMS Swagger UI is at `http://localhost:8080/swagger-ui.html`. The assistant Swagger UI is available only from the Docker network at `http://assistant-service:8081/swagger-ui.html`.

## Architecture

```mermaid
flowchart LR
  Client --> API[Spring Boot LMS API :8080]
  API --> Oracle[(Oracle 23ai Free)]
  API --> Redis[(Redis cache)]
  API -. internal HTTP + shared key .-> Assistant[assistant-service :8081]
  Assistant --> Gemini[Gemini by default, configurable provider]
```

The current Mermaid ERD is maintained in [docs/erd.md](docs/erd.md); the courses table stores `course_level` while the Java and API field remains `level`.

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

Requirements: Java 21 and Docker Compose. Create `.env` from `.env.example` (a local `.env` is already provided); the database, JWT, and internal service secrets are local-only random values. Fill `AI_API_KEY` from your provider when you want live AI responses; it is intentionally blank by default. Run `docker compose up --build -d` to start Oracle, Redis, and both services. Compose waits for healthy dependencies; LMS port `8080` is published, Oracle and Redis bind only to host loopback, and assistant port `8081` remains internal. Both service images use multi-stage builds and run as non-root users.

To run a service directly on the host, set its environment variables and activate `dev` or `prod`; the default profile is `dev`. The LMS `prod` profile disables SQL logging and requires database, Redis, JWT, CORS, and assistant settings. Assistant `prod` requires `INTERNAL_ASSISTANT_KEY`; the AI key may remain empty, in which case model requests return `503 AI_PROVIDER_UNAVAILABLE`. LMS schema initialization is always enabled and Hibernate uses `ddl-auto=validate`.

| Environment variable | Purpose | Example/default |
| --- | --- | --- |
| `DB_URL` | Oracle JDBC URL | `jdbc:oracle:thin:@oracle:1521/FREEPDB1` in Compose |
| `DB_USERNAME` | Oracle application user | `lms` |
| `DB_PASSWORD` | Oracle and application-user password | Random local value in `.env` |
| `JWT_SECRET` | LMS HMAC signing secret | Random local value, at least 32 characters |
| `REDIS_HOST` | LMS Redis hostname | `redis` in Compose |
| `REDIS_PORT` | LMS Redis port | `6379` |
| `INTERNAL_ASSISTANT_KEY` | Shared secret sent by LMS in `X-Internal-Key` | Random local value shared by both services |
| `ASSISTANT_URL` | LMS-to-assistant base URL | `http://assistant-service:8081` |
| `ACCESS_TOKEN_TTL` | LMS access token lifetime | `15m` |
| `REFRESH_TOKEN_TTL` | LMS refresh token lifetime | `7d` |
| `ASSISTANT_RATE_LIMIT` | Per-student lesson question count | `10` |
| `ASSISTANT_RATE_WINDOW` | Assistant question limit window | `1h` |
| `ASSISTANT_TIMEOUT` | LMS timeout for assistant HTTP calls | `20s` |
| `CORS_ORIGIN` | Single permitted browser origin | `http://localhost:3000` |
| `AI_PROVIDER` | Spring AI chat provider | `google-genai` (or `openai`) |
| `AI_MODEL` | Model name for the selected provider | `gemini-2.5-flash` by default; set an OpenAI model when selecting `openai` |
| `AI_API_KEY` | Provider key; deliberately blank in `.env.example` | Fill locally for live model calls |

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

Assistant service has one separate internal endpoint (not prefixed with `/api/v1`):

| Method | Path | Role | Description |
| --- | --- | --- | --- |
| `POST` | `/internal/assist` | LMS service with `X-Internal-Key` | Generate a lesson answer or score-free feedback draft |

## Security and SQL safety

CSRF protection is disabled because authentication uses stateless bearer tokens in the `Authorization` header, not browser cookies. Browsers do not attach these tokens automatically to cross-site form requests, so they are not ambient credentials.

Concatenating user input into SQL changes the SQL program itself; for example, `"... WHERE title = '" + q + "'"` can let a quote or injected predicate alter the filter. `CohortReportDao` instead sends the minimum count through a `?` placeholder to `JdbcTemplate`, so input remains a bound value and cannot become SQL syntax.

Course details are cached in Redis for ten minutes because the detail response joins instructor, tags, and lessons and is expensive to load repeatedly; course mutations evict those entries. The filtered course list is not cached because its query space grows across text, level, tag, page, size, and sorting combinations, making it high-cardinality and more prone to stale page results.

If the assistant is down or times out, a lesson question returns `503 ASSISTANT_UNAVAILABLE`. Batch feedback drafts continue independently and return total/succeeded/failed counts; failed drafts are not persisted.

## Validation and API clients

Run the LMS checks from `lms-service` with `.\mvnw.cmd --batch-mode verify`, and assistant checks with `.\mvnw.cmd -f ..\assistant-service\pom.xml --batch-mode verify`. Both service test suites use JUnit 5; assistant unit tests mock Spring AI’s `ChatClient.Builder`. `LmsJourneyIntegrationTest` runs in the Maven `verify` phase, requires Docker, starts Oracle and Redis through Testcontainers, and verifies registration through certificate verification plus assistant-down behavior. No live provider call is made unless `AI_API_KEY` is set.

Import `postman/route-lms.postman_collection.json` and `postman/route-lms.postman_environment.json` into Postman. Login requests save access tokens automatically; use the setup requests to capture the IDs needed by later requests.

## Implemented extras

- Slow service calls over `500 ms` are logged through AOP without logging passwords or tokens.
- Enrollment and certificate events are published and logged by separate listeners.
- Lesson questions are rate-limited per student; batch AI feedback uses bounded virtual-thread concurrency and continues after individual failures.
- Redis caches course details for ten minutes; the catalog list remains uncached to avoid high-cardinality and stale-page results.

## Deployment and demo

- Follow [docs/deployment.md](docs/deployment.md) for a production-profile AWS EC2 deployment walkthrough (no cloud resources are created by this project).
- Follow [docs/demo.md](docs/demo.md) for a timed ten-minute demo and short answers to likely questions.
- The assistant JSON contract is documented in [docs/assistant-contract.md](docs/assistant-contract.md).