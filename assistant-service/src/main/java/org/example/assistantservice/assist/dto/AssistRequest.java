package org.example.assistantservice.assist.dto;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes({
        @JsonSubTypes.Type(value = AssistRequest.LessonQuestion.class, name = "LESSON_QUESTION"),
        @JsonSubTypes.Type(value = AssistRequest.FeedbackDraft.class, name = "FEEDBACK_DRAFT")
})
public sealed interface AssistRequest permits AssistRequest.LessonQuestion, AssistRequest.FeedbackDraft {
    record LessonQuestion(@NotNull @Valid LessonQuestionPayload payload) implements AssistRequest {
    }

    record FeedbackDraft(@NotNull @Valid FeedbackDraftPayload payload) implements AssistRequest {
    }

    record LessonQuestionPayload(
            @NotBlank @Size(max = 150) String lessonTitle,
            @NotBlank @Size(max = 100_000) String lessonContent,
            @NotBlank @Size(max = 5_000) String question) {
    }

    record FeedbackDraftPayload(
            @NotBlank @Size(max = 100_000) String assignmentDescription,
            @NotNull @Positive Integer maxScore,
            @NotBlank @Size(max = 200_000) String submission) {
    }
}