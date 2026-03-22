package com.divination.mvp;

import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class DivinationService {

    private final SafetyGuard safetyGuard;

    public DivinationService(SafetyGuard safetyGuard) {
        this.safetyGuard = safetyGuard;
    }

    public DivinationResponse divine(DivinationRequest request) {
        String question = request.question().trim();
        String system = request.system().trim().toLowerCase();

        if (!system.equals("yixue") && !system.equals("tarot")) {
            throw new IllegalArgumentException("请选择有效的占卜体系。");
        }

        if (safetyGuard.isHighRisk(question)) {
            return new DivinationResponse(
                    "div_" + Instant.now().toEpochMilli(),
                    system,
                    system.equals("yixue") ? "易学体系" : "塔罗体系",
                    question,
                    "这个问题更适合以现实支持与专业帮助为先。",
                    "当前请求触及高风险主题，系统不会给出确定性预言或替代专业建议。更稳妥的做法，是先寻求现实世界中的可靠支持，再把占卜作为自我整理情绪的辅助。",
                    List.of(
                            "你需要的是更稳定的现实支点",
                            "情绪与风险判断不应交给占卜替代",
                            "优先联系相应领域的专业人士或可信任的人"
                    ),
                    List.of(
                            "先暂停追求确定答案，转向具体帮助",
                            "如果问题涉及健康、法律或安全，请尽快联系专业机构",
                            "把当前最需要处理的现实问题列成清单"
                    ),
                    "结果仅供参考，不能替代医疗、法律、金融或心理危机支持。",
                    "spring-mvp"
            );
        }

        if (system.equals("yixue")) {
            return new DivinationResponse(
                    "div_" + Instant.now().toEpochMilli(),
                    "yixue",
                    "易学体系",
                    question,
                    "当前更适合顺势观察，而不是仓促定论。",
                    "从趋势上看，这件事并非没有推进空间，但成败更受时机与内外配合影响。若现在急于求成，容易只看到局部信号；若先辨清势能与阻力，接下来的动作会更稳。",
                    List.of(
                            "外部条件正在变化，但尚未完全定型",
                            "你已经感知到机会，只是仍缺最后的确认",
                            "时机判断比情绪判断更关键"
                    ),
                    List.of(
                            "先观察最近一个阶段的重复信号",
                            "把可控因素和不可控因素分开判断",
                            "以小步试探代替一次性押注"
                    ),
                    "结果仅供参考，请结合现实判断。",
                    "spring-mvp"
            );
        }

        return new DivinationResponse(
                "div_" + Instant.now().toEpochMilli(),
                "tarot",
                "塔罗体系",
                question,
                "答案正在形成，但你需要先对自己的真实倾向更诚实。",
                "这件事的关键不只在外部结果，也在你是否已经准备好面对改变后的责任。眼下像是一张处于过渡阶段的牌面，提示你先整理内在动机，再决定下一步会更有力量。",
                List.of(
                        "你对结果抱有期待，也担心失控",
                        "关系、边界或自我价值感是此题的隐性核心",
                        "真正的阻碍可能来自迟疑而不是机会本身"
                ),
                List.of(
                        "先写下你最想得到和最害怕失去的东西",
                        "把决定拆成两个较小的行动",
                        "等内心更清晰时再做最终判断"
                ),
                "结果仅供参考，请结合现实判断。",
                "spring-mvp"
        );
    }
}
