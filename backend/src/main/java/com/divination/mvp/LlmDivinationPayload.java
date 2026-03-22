package com.divination.mvp;

import java.util.List;

public record LlmDivinationPayload(
        String summary,
        String interpretation,
        List<String> signals,
        List<String> advice,
        String disclaimer
) {
}
