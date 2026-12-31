package org.example.assistantservice.assist.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.example.assistantservice.assist.dto.AssistRequest;
import org.example.assistantservice.assist.dto.AssistResponse;
import org.example.assistantservice.assist.security.InternalKeyVerifier;
import org.example.assistantservice.assist.service.AssistantService;
import org.example.assistantservice.common.error.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal")
@Tag(name = "Internal assistant")
public class AssistantController {
    private final AssistantService assistantService;
    private final InternalKeyVerifier internalKeyVerifier;

    public AssistantController(AssistantService assistantService, InternalKeyVerifier internalKeyVerifier) {
        this.assistantService = assistantService;
        this.internalKeyVerifier = internalKeyVerifier;
    }

    @PostMapping("/assist")
    @Operation(summary = "Generate a lesson answer or feedback draft for the LMS service")
    public ResponseEntity<AssistResponse> assist(
            @RequestHeader(value = "X-Internal-Key", required = false) String internalKey,
            @Valid @RequestBody AssistRequest request) {
        if (!internalKeyVerifier.isValid(internalKey)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Invalid internal key");
        }
        return ResponseEntity.ok(assistantService.assist(request));
    }
}