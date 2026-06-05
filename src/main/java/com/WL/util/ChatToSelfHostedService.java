package com.WL.util;

import java.io.IOException;

/**
 * Thin wrapper to send chat prompts to the self-hosted service.
 */
public class ChatToSelfHostedService {
    private final SelfHostedAIService client;

    public ChatToSelfHostedService(String apiUrl) {
        this.client = new SelfHostedAIService(apiUrl);
    }

    public String chat(String systemPrompt, String userPrompt) throws IOException {
        return client.sendChat(systemPrompt, userPrompt, 0.2, 512, 0.9);
    }
}

