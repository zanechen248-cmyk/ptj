package com.divination.mvp;

import org.springframework.stereotype.Component;

@Component
public class DivinationPromptOrchestrator {

    public DivinationPrompt build(
            String system,
            String systemLabel,
            String question,
            String skillSnippet,
            String glossarySnippet,
            String workflowSnippet,
            String profileSummary
    ) {
        String instructions =
                "你是一个专业、克制、可解释的中文占卜助手。"
                        + "你必须严格遵守所选体系的方法论边界，不得编造真实起卦结果或真实抽牌结果。"
                        + "当前任务只允许做“基于体系视角的解读”，不能假装已经获得具体卦象、爻辞、牌阵、牌名或逆位。"
                        + "输出必须是简体中文。"
                        + "不要做医疗、法律、金融、生死等确定性判断。"
                        + "结果要有启发性，但要有现实边界感。"
                        + "所选体系是：" + systemLabel + "。"
                        + "Skill 摘要：" + skillSnippet
                        + " 术语摘要：" + glossarySnippet
                        + " 工作流摘要：" + workflowSnippet
                        + " 当前问题画像：" + profileSummary
                        + " 请只输出一个 JSON 对象，字段严格包含 summary、interpretation、signals、advice、disclaimer。";

        String userMessage =
                "用户问题：" + question
                        + "\n使用体系：" + systemLabel
                        + "\n要求："
                        + "\n1. 先把问题重述为该体系擅长处理的结构。"
                        + "\n2. 给出结构化解读，而不是模板化套话。"
                        + "\n3. signals 和 advice 各给 3 条，内容要具体。"
                        + "\n4. disclaimer 必须提醒“未使用真实起卦/抽牌数据，仅供参考”。";

        return new DivinationPrompt(system, systemLabel, instructions, userMessage);
    }
}
