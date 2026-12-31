package org.example.lmsservice.assistant.service;

import lombok.RequiredArgsConstructor;
import org.example.lmsservice.grading.entity.Submission;
import org.example.lmsservice.grading.repository.SubmissionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class AssistantFeedbackPersistenceService {
    private final SubmissionRepository submissionRepository;

    @Transactional
    public void saveDrafts(Map<Long, String> drafts) {
        if (drafts.isEmpty()) {
            return;
        }
        for (Submission submission : submissionRepository.findAllById(drafts.keySet())) {
            submission.setAiFeedbackDraft(drafts.get(submission.getId()));
        }
    }
}