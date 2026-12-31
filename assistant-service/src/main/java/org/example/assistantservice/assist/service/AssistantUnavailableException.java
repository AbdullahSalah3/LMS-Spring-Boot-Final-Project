package org.example.assistantservice.assist.service;

public class AssistantUnavailableException extends RuntimeException {
    public AssistantUnavailableException() {
        super("The AI provider is unavailable");
    }
}