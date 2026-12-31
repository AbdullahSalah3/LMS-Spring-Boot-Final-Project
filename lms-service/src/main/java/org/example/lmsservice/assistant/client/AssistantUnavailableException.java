package org.example.lmsservice.assistant.client;

public class AssistantUnavailableException extends RuntimeException {
    public AssistantUnavailableException() {
        super("Assistant service is unavailable");
    }
}