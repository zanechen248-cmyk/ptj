package com.divination.mvp;

import java.util.List;

public record DivinationResponse(
        String requestId,
        String system,
        String systemLabel,
        String question,
        String summary,
        String interpretation,
        List<String> signals,
        List<String> advice,
        String disclaimer,
        String provider
) {
}
