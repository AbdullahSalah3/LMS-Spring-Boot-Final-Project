package org.example.assistantservice.assist.controller;

import org.example.assistantservice.assist.dto.AssistResponse;
import org.example.assistantservice.assist.security.InternalKeyVerifier;
import org.example.assistantservice.assist.service.AssistantService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AssistantController.class)
class AssistantControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AssistantService assistantService;

    @MockitoBean
    private InternalKeyVerifier internalKeyVerifier;

    @Test
    void acceptsValidInternalKeyAndReturnsContractResponse() throws Exception {
        when(internalKeyVerifier.isValid("shared-secret")).thenReturn(true);
        when(assistantService.assist(any())).thenReturn(new AssistResponse("The lesson describes a class."));

        mockMvc.perform(post("/internal/assist")
                        .header("X-Internal-Key", "shared-secret")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"type":"LESSON_QUESTION","payload":{"lessonTitle":"Java",\
                                "lessonContent":"Classes are blueprints.","question":"What is a class?"}}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("The lesson describes a class."));
    }

    @Test
    void rejectsMissingOrIncorrectInternalKeyWithStandardErrorShape() throws Exception {
        when(internalKeyVerifier.isValid(null)).thenReturn(false);

        mockMvc.perform(post("/internal/assist")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"type":"LESSON_QUESTION","payload":{"lessonTitle":"Java",\
                                "lessonContent":"Classes are blueprints.","question":"What is a class?"}}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.path").value("/internal/assist"))
                .andExpect(jsonPath("$.fieldErrors").isMap());

        verify(assistantService, never()).assist(any());
    }

    @Test
    void validatesRequestPayload() throws Exception {
        when(internalKeyVerifier.isValid("shared-secret")).thenReturn(true);

        mockMvc.perform(post("/internal/assist")
                        .header("X-Internal-Key", "shared-secret")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"type":"LESSON_QUESTION","payload":{"lessonTitle":"",\
                                "lessonContent":" ","question":""}}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors['payload.lessonTitle']").exists());

        verify(assistantService, never()).assist(any());
    }
}