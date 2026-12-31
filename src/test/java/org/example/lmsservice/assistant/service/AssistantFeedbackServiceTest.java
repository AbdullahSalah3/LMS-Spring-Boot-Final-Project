package org.example.lmsservice.assistant.service;

import org.example.lmsservice.assistant.client.AssistantClient;
import org.example.lmsservice.assistant.client.AssistantUnavailableException;
import org.example.lmsservice.assistant.dto.AssistantResponse;
import org.example.lmsservice.assistant.dto.FeedbackDraftTask;
import org.example.lmsservice.user.entity.LmsUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AssistantFeedbackServiceTest {
    @Mock
    private AssistantFeedbackPreparationService preparationService;
    @Mock
    private AssistantFeedbackPersistenceService persistenceService;
    @Mock
    private AssistantClient assistantClient;
    private AssistantFeedbackService assistantFeedbackService;

    @BeforeEach
    void setUp() {
        assistantFeedbackService = new AssistantFeedbackService(preparationService, persistenceService, assistantClient);
    }

    @Test
    void limitsConcurrentRequestsToFive() throws InterruptedException {
        List<FeedbackDraftTask> tasks = tasks(15);
        AtomicInteger active = new AtomicInteger();
        AtomicInteger maximumActive = new AtomicInteger();
        when(preparationService.prepare(eq(4L), any(LmsUser.class))).thenReturn(tasks);
        when(assistantClient.draftFeedback(eq("Assignment"), eq(100), any(String.class)))
                .thenAnswer(invocation -> {
                    int current = active.incrementAndGet();
                    maximumActive.accumulateAndGet(current, Math::max);
                    Thread.sleep(20);
                    active.decrementAndGet();
                    return new AssistantResponse("Draft");
                });

        var result = assistantFeedbackService.draftFeedback(4L, instructor());

        assertEquals(15, result.total());
        assertEquals(15, result.succeeded());
        assertEquals(0, result.failed());
        assertEquals(5, maximumActive.get());
        verify(persistenceService).saveDrafts(anyMap());
    }

    @Test
    void oneAssistantFailureDoesNotStopOtherDrafts() {
        List<FeedbackDraftTask> tasks = tasks(3);
        when(preparationService.prepare(eq(4L), any(LmsUser.class))).thenReturn(tasks);
        when(assistantClient.draftFeedback(eq("Assignment"), eq(100), any(String.class)))
                .thenAnswer(invocation -> {
                    String submission = invocation.getArgument(2);
                    if (submission.equals("Submission 2")) {
                        throw new AssistantUnavailableException();
                    }
                    return new AssistantResponse("Draft");
                });

        var result = assistantFeedbackService.draftFeedback(4L, instructor());

        assertEquals(3, result.total());
        assertEquals(2, result.succeeded());
        assertEquals(1, result.failed());
        verify(persistenceService).saveDrafts(Map.of(1L, "Draft", 3L, "Draft"));
    }

    private List<FeedbackDraftTask> tasks(int count) {
        return IntStream.rangeClosed(1, count)
                .mapToObj(id -> new FeedbackDraftTask((long) id, "Assignment", 100, "Submission " + id)).toList();
    }

    private LmsUser instructor() {
        LmsUser instructor = new LmsUser();
        instructor.setId(20L);
        return instructor;
    }
}