package org.example.lmsservice.assistant.dto;

import java.util.Map;

public record AssistantRequest(String type, Map<String, Object> payload) {
}