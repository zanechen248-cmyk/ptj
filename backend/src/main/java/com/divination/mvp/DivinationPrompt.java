package com.divination.mvp;

public record DivinationPrompt(
        String system,
        String systemLabel,
        String instructions,
        String userMessage
) {
}
