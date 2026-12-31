package org.example.lmsservice.assistant.service;

import lombok.RequiredArgsConstructor;
import org.example.lmsservice.assistant.client.AssistantClient;
import org.example.lmsservice.assistant.client.AssistantUnavailableException;
import org.example.lmsservice.assistant.dto.AssistantResponse;
import org.example.lmsservice.assistant.dto.FeedbackDraftResult;
import org.example.lmsservice.assistant.dto.FeedbackDraftTask;
import org.example.lmsservice.user.entity.LmsUser;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AssistantFeedbackService {
    private static final int MAX_CONCURRENT_REQUESTS = 5;

    private final AssistantFeedbackPreparationService preparationService;
    private final AssistantFeedbackPersistenceService persistenceService;
    private final AssistantClient assistantClient;
    private final Semaphore concurrencyLimiter = new Semaphore(MAX_CONCURRENT_REQUESTS);

    public FeedbackDraftResult draftFeedback(Long assignmentId, LmsUser instructor) {
        List<FeedbackDraftTask> tasks = preparationService.prepare(assignmentId, instructor);
        if (tasks.isEmpty()) {
            return new FeedbackDraftResult(0, 0, 0);
        }

        List<DraftResult> results;
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            List<CompletableFuture<DraftResult>> futures = tasks.stream()
                    .map(task -> CompletableFuture.supplyAsync(() -> createDraft(task), executor)).toList();
            results = futures.stream().map(CompletableFuture::join).toList();
        }
        Map<Long, String> successfulDrafts = results.stream().filter(DraftResult::succeeded)
                .collect(Collectors.toMap(DraftResult::submissionId, DraftResult::content));
        persistenceService.saveDrafts(successfulDrafts);
        int succeeded = successfulDrafts.size();
        return new FeedbackDraftResult(tasks.size(), succeeded, tasks.size() - succeeded);
    }

    private DraftResult createDraft(FeedbackDraftTask task) {
        boolean acquired = false;
        try {
            concurrencyLimiter.acquire();
            acquired = true;
            AssistantResponse response = assistantClient.draftFeedback(task.assignmentDescription(), task.maxScore(),
                    task.submission());
            if (response == null || response.content() == null) {
                return DraftResult.failed(task.submissionId());
            }
            return new DraftResult(task.submissionId(), response.content(), true);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return DraftResult.failed(task.submissionId());
        } catch (AssistantUnavailableException exception) {
            return DraftResult.failed(task.submissionId());
        } finally {
            if (acquired) {
                concurrencyLimiter.release();
            }
        }
    }

    private record DraftResult(Long submissionId, String content, boolean succeeded) {
        private static DraftResult failed(Long submissionId) {
            return new DraftResult(submissionId, null, false);
        }
    }
}