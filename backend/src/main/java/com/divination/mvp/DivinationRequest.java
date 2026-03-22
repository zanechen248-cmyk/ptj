package com.divination.mvp;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DivinationRequest(
        @NotBlank(message = "问题不能为空。")
        @Size(min = 4, max = 200, message = "问题长度需在 4 到 200 个字符之间。")
        String question,

        @NotBlank(message = "体系不能为空。")
        String system,

        @Size(max = 512, message = "API Key 长度异常。")
        String apiKey
) {
}
