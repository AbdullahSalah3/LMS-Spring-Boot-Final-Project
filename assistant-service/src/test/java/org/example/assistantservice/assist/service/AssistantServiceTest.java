package org.example.assistantservice.assist.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.assistantservice.assist.dto.AssistRequest;
import org.example.assistantservice.assist.dto.AssistResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.ObjectProvider;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AssistantServiceTest {
    private final ObjectProvider<ChatClient.Builder> builderProvider = mock();
    private final ChatClient.Builder builder = mock();
    private final ChatClient chatClient = mock();
    private final ChatClient.ChatClientRequestSpec requestSpec = mock();
    private final ChatClient.CallResponseSpec responseSpec = mock();

    private AssistantService assistantService;

    @BeforeEach
    void setUp() {
        assistantService = new AssistantService(builderProvider, new ObjectMapper(), "test-api-key");
        when(builderProvider.getIfAvailable()).thenReturn(builder);
        when(builder.build()).thenReturn(chatClient);
        when(chatClient.prompt()).thenReturn(requestSpec);
        when(requestSpec.system(anyString())).thenReturn(requestSpec);
        when(requestSpec.user(anyString())).thenReturn(requestSpec);
        when(requestSpec.call()).thenReturn(responseSpec);
    }

    @Test
    void answersLessonQuestionUsingOnlyLessonPrompt() {
        when(responseSpec.content()).thenReturn("A class is a blueprint.");
        AssistRequest request = new AssistRequest.LessonQuestion(new AssistRequest.LessonQuestionPayload(
                "Classes", "A class is a blueprint for objects.", "What is a class?"));

        AssistResponse result = assistantService.assist(request);

        assertEquals("A class is a blueprint.", result.content());
        verify(requestSpec).system(org.mockito.ArgumentMatchers.contains("only factual information stated in the lesson content"));
        verify(requestSpec).user(org.mockito.ArgumentMatchers.contains("A class is a blueprint for objects."));
    }

    @Test
    void draftsFeedbackWithoutAskingForAScore() {
        when(responseSpec.content()).thenReturn("Strengths: Clear structure. Problems: Missing tests. Suggestion: Add a test.");
        AssistRequest request = new AssistRequest.FeedbackDraft(new AssistRequest.FeedbackDraftPayload(
                "Build a REST endpoint", 100, "I built the endpoint and added validation."));

        AssistResponse result = assistantService.assist(request);

        assertEquals("Strengths: Clear structure. Problems: Missing tests. Suggestion: Add a test.", result.content());
        verify(requestSpec).system(org.mockito.ArgumentMatchers.contains("Do not assign, estimate, or mention"));
        verify(requestSpec).user(org.mockito.ArgumentMatchers.contains("\"maxScore\":100"));
    }

    @Test
    void reportsProviderUnavailableWhenNoChatModelIsConfigured() {
        when(builderProvider.getIfAvailable()).thenReturn(null);
        AssistRequest request = new AssistRequest.LessonQuestion(new AssistRequest.LessonQuestionPayload(
                "Classes", "Lesson", "Question"));

        assertThrows(AssistantUnavailableException.class, () -> assistantService.assist(request));
        verify(chatClient, never()).prompt();
    }

    @Test
    void reportsProviderUnavailableWithoutApiKeyWithoutCallingTheModel() {
        assistantService = new AssistantService(builderProvider, new ObjectMapper(), " ");
        AssistRequest request = new AssistRequest.LessonQuestion(new AssistRequest.LessonQuestionPayload(
                "Classes", "Lesson", "Question"));

        assertThrows(AssistantUnavailableException.class, () -> assistantService.assist(request));
        verify(builderProvider, never()).getIfAvailable();
    }
}