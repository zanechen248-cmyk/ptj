package com.divination.mvp;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class OpenAiProperties {

    @Value("${openai.enabled:true}")
    private boolean enabled;

    @Value("${openai.api-key:}")
    private String apiKey;

    @Value("${openai.base-url:https://api.openai.com/v1}")
    private String baseUrl;

    @Value("${openai.model:gpt-5-mini}")
    private String model;

    public boolean enabled() {
        return enabled;
    }

    public String apiKey() {
        return apiKey == null ? "" : apiKey.trim();
    }

    public String baseUrl() {
        return baseUrl;
    }

    public String model() {
        return model;
    }
}
