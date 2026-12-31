# Route LMS demo script (10 minutes)

## Before the demo

- Start the stack with `docker compose up --build -d` and wait for both app health checks.
- Import the Postman collection and environment from `postman/`; select `Route LMS local`.
- Confirm `AI_API_KEY` is set if you plan to show a live answer or feedback draft. If it is blank, explain the expected `503 AI_PROVIDER_UNAVAILABLE` rather than presenting a fabricated result.
- The seeded development accounts use `RouteLms2026`; use the instructor, student, and admin login requests to save their tokens.

## Timed walkthrough

| Time | Demo action | What to point out |
| --- | --- | --- |
| 0:00–1:00 | Show the monorepo layout and `docker compose ps`; open the LMS Swagger UI. | Two services, Oracle, Redis, health checks, and only LMS port `8080` published. |
| 1:00–2:00 | Register a student and log in using the Postman request. | Registration validates input; login saves access and refresh tokens automatically. |
| 2:00–3:00 | List published courses and open course detail. | Pagination and `@EntityGraph` detail loading; compare the two query logs in the README. |
| 3:00–4:30 | Enroll the student in an open cohort and complete a lesson. | Enrollment checks run transactionally; completion is idempotent and contributes to progress. |
| 4:30–5:30 | Ask a lesson question. | LMS sends the contract payload and `X-Internal-Key`; answer is constrained to lesson content. |
| 5:30–7:00 | Submit assignment, request AI feedback, and grade as instructor. | Feedback drafts contain strengths, problems, and one suggestion, but no score; instructor grading remains authoritative. |
| 7:00–8:30 | Close the cohort as admin and verify a certificate. | Passing enrollments receive unique verification codes in the same close transaction. |
| 8:30–9:15 | Open leaderboard and cohort report. | Leaderboard ordering and parameterized `JdbcTemplate` report query. |
| 9:15–10:00 | Explain health/error handling and show the docs. | Assistant failure becomes `503`; batch feedback continues for other submissions. |

## Likely questions

- **Why is CSRF disabled?** LMS auth is stateless and uses bearer tokens in the `Authorization` header, not ambient cookies. Browsers do not attach those tokens automatically to cross-site form requests.
- **What is N+1 and how is it fixed?** Lazy loading can issue one course query plus separate queries for related instructor, tags, and lessons. The detail repository uses one `@EntityGraph` join query; the before/after SQL logs are in the README.
- **Why cache course details but not the list?** Details load several relationships and are reused, while list keys multiply across query, tag, level, page, size, and sorting and can make stale pages harder to manage.
- **What happens when the assistant is down?** Lesson asks return `503 ASSISTANT_UNAVAILABLE`; batch feedback records individual failures and keeps processing other submissions.
- **How is the report protected from SQL injection?** The enrollment threshold is bound through a `?` parameter in `JdbcTemplate`, never concatenated into SQL.
- **Can AI grade a submission?** No. The assistant generates a score-free draft; an authorized instructor sets the score and final grade.