package org.example.lmsservice.assistant.client;

import org.example.lmsservice.common.config.LmsProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.net.http.HttpClient;

@Configuration
public class AssistantClientConfig {
    @Bean
    HttpClient assistantHttpClient(LmsProperties properties) {
        return HttpClient.newBuilder().connectTimeout(properties.getAssistantTimeout()).build();
    }
}