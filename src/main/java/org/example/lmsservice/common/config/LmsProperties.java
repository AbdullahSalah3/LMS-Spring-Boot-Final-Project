package org.example.lmsservice.common.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@Getter
@Setter
@ConfigurationProperties(prefix = "app")
public class LmsProperties {
    private String corsOrigin = "http://localhost:3000";
    private Duration accessTokenTtl = Duration.ofMinutes(15);
    private Duration refreshTokenTtl = Duration.ofDays(7);
    private String jwtSecret = "dev-only-secret-change-this-to-a-long-random-value";
    private String assistantUrl = "http://localhost:8081";
    private String internalAssistantKey = "dev-only-assistant-key";
    private int assistantRateLimit = 10;
    private Duration assistantRateWindow = Duration.ofHours(1);
    private Duration assistantTimeout = Duration.ofSeconds(20);
}