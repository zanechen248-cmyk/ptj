package com.divination.mvp;

import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class SafetyGuard {

    private static final List<String> HIGH_RISK_KEYWORDS = List.of(
            "癌",
            "肿瘤",
            "药",
            "诊断",
            "离婚官司",
            "诉讼",
            "股票",
            "基金",
            "暴富",
            "自杀",
            "死亡"
    );

    public boolean isHighRisk(String question) {
        return HIGH_RISK_KEYWORDS.stream().anyMatch(question::contains);
    }
}
