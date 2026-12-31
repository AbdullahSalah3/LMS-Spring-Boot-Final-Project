package org.example.assistantservice.assist.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Component
public class InternalKeyVerifier {
    private final String expectedKey;

    public InternalKeyVerifier(@Value("${app.internal-key}") String expectedKey) {
        this.expectedKey = expectedKey;
    }

    public boolean isValid(String suppliedKey) {
        return suppliedKey != null && MessageDigest.isEqual(
                expectedKey.getBytes(StandardCharsets.UTF_8), suppliedKey.getBytes(StandardCharsets.UTF_8));
    }
}