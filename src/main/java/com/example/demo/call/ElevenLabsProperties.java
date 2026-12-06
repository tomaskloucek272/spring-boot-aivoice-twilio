package com.example.demo.call;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "elevenlabs")
public record ElevenLabsProperties(
        String apiKey,
        String baseUrl,
        String agentId,
        String agentPhoneNumberId,
        Webhook webhook) {

    public record Webhook(String secret) {
    }
}
