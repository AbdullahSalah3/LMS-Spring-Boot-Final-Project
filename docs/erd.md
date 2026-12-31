# Route LMS ERD

```mermaid
erDiagram
  USERS ||--o{ REFRESH_TOKENS : owns
  USERS ||--o{ COURSES : teaches
  COURSES {
    bigint id PK
    string title
    string description
    string course_level
    string status
    bigint instructor_id FK
    bigint prerequisite_id FK
  }
  COURSES ||--o{ LESSONS : contains
  COURSES }o--o{ TAGS : tagged
  COURSES ||--o{ COHORTS : runs
  COURSES o|--o{ COURSES : prerequisite
  USERS ||--o{ ENROLLMENTS : makes
  COHORTS ||--o{ ENROLLMENTS : includes
  ENROLLMENTS ||--o{ LESSON_PROGRESS : tracks
  LESSONS ||--o{ LESSON_PROGRESS : completed
  COHORTS ||--o{ ASSIGNMENTS : assigns
  ASSIGNMENTS ||--o{ SUBMISSIONS : receives
  USERS ||--o{ SUBMISSIONS : authors
  ENROLLMENTS ||--o| CERTIFICATES : earns
```