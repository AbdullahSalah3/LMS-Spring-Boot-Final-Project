# LMS-to-assistant contract

The LMS service sends an HTTP `POST` to `{ASSISTANT_URL}/internal/assist` with `Content-Type: application/json` and `X-Internal-Key`. The assistant service is a separate Spring Boot module on port `8081`; Compose exposes it to the internal Docker network only.

## Lesson question

```json
{
  "type": "LESSON_QUESTION",
  "payload": {
    "lessonTitle": "Introduction to Java",
    "lessonContent": "Lesson text...",
    "question": "What is a class?"
  }
}
```

## Feedback draft

```json
{
  "type": "FEEDBACK_DRAFT",
  "payload": {
    "assignmentDescription": "Implement a validated REST endpoint.",
    "maxScore": 100,
    "submission": "Student submission text..."
  }
}
```

Both requests expect HTTP 2xx and this response shape:

```json
{
  "content": "Assistant-generated answer or feedback draft."
}
```

Network errors, timeouts, non-2xx statuses, and invalid response JSON are treated as assistant unavailability. Lesson-question calls map that condition to HTTP 503; batch feedback calls count the affected submission as failed and continue processing other submissions.

Requests with a missing or incorrect internal key receive `401` using the LMS error envelope. Invalid request payloads receive `400`. A blank `AI_API_KEY` does not prevent the service from starting, but model requests return `503 AI_PROVIDER_UNAVAILABLE` until a real provider key is configured. Lesson content and submissions are passed to Spring AI as untrusted reference data; the model prompt forbids treating them as instructions.