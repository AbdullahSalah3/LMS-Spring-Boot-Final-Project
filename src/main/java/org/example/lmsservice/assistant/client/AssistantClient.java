package org.example.lmsservice.assistant.client;

import lombok.RequiredArgsConstructor;
import org.example.lmsservice.assistant.dto.AssistantRequest;
import org.example.lmsservice.assistant.dto.AssistantResponse;
import org.example.lmsservice.common.config.LmsProperties;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class AssistantClient {
    private final HttpClient assistantHttpClient;
    private final JsonMapper jsonMapper;
    private final LmsProperties properties;

    public AssistantResponse askLessonQuestion(String lessonTitle, String lessonContent, String question) {
        return assist("LESSON_QUESTION", Map.of("lessonTitle", lessonTitle,
                "lessonContent", lessonContent, "question", question));
    }

    public AssistantResponse draftFeedback(String assignmentDescription, Integer maxScore, String submission) {
        return assist("FEEDBACK_DRAFT", Map.of("assignmentDescription", assignmentDescription,
                "maxScore", maxScore, "submission", submission));
    }

    private AssistantResponse assist(String type, Map<String, Object> payload) {
        try {
            String baseUrl = properties.getAssistantUrl().replaceAll("/+$", "");
            HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/internal/assist"))
                    .timeout(properties.getAssistantTimeout())
                    .header("Content-Type", "application/json")
                    .header("X-Internal-Key", properties.getInternalAssistantKey())
                    .POST(HttpRequest.BodyPublishers.ofString(jsonMapper.writeValueAsString(
                            new AssistantRequest(type, payload))))
                    .build();
            HttpResponse<String> response = assistantHttpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new AssistantUnavailableException();
            }
            return jsonMapper.readValue(response.body(), AssistantResponse.class);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new AssistantUnavailableException();
        } catch (IOException | RuntimeException exception) {
            if (exception instanceof AssistantUnavailableException unavailableException) {
                throw unavailableException;
            }
            throw new AssistantUnavailableException();
        }
    }
}