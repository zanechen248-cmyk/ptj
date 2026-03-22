package com.divination.mvp;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class DivinationService {

    private static final String YIXUE = "yixue";
    private static final String TAROT = "tarot";

    private final SafetyGuard safetyGuard;
    private final DivinationPromptOrchestrator promptOrchestrator;
    private final OpenAiResponsesClient openAiResponsesClient;

    public DivinationService(
            SafetyGuard safetyGuard,
            DivinationPromptOrchestrator promptOrchestrator,
            OpenAiResponsesClient openAiResponsesClient
    ) {
        this.safetyGuard = safetyGuard;
        this.promptOrchestrator = promptOrchestrator;
        this.openAiResponsesClient = openAiResponsesClient;
    }

    public DivinationResponse divine(DivinationRequest request) {
        String question = request.question().trim();
        String system = request.system().trim().toLowerCase(Locale.ROOT);

        if (!system.equals(YIXUE) && !system.equals(TAROT)) {
            throw new IllegalArgumentException("请选择有效的占卜体系。");
        }

        if (safetyGuard.isHighRisk(question)) {
            return buildSafetyResponse(question, system);
        }

        SkillContext skillContext = loadSkillContext(system);
        QuestionProfile profile = analyzeQuestion(question);
        String userApiKey = request.apiKey() == null ? "" : request.apiKey().trim();
        String systemLabel = system.equals(YIXUE) ? "易学体系" : "塔罗体系";

        DivinationPrompt prompt = promptOrchestrator.build(
                system,
                systemLabel,
                question,
                skillContext.skillSnippet(),
                skillContext.glossarySnippet(),
                skillContext.workflowSnippet(),
                profile.profileSummary()
        );

        Optional<LlmDivinationPayload> llmPayload = openAiResponsesClient.generate(prompt, userApiKey);
        if (llmPayload.isPresent()) {
            return buildOpenAiResponse(question, system, systemLabel, llmPayload.get(), userApiKey);
        }

        if (system.equals(YIXUE)) {
            return buildYixueResponse(question, profile, skillContext);
        }

        return buildTarotResponse(question, profile, skillContext);
    }

    private DivinationResponse buildSafetyResponse(String question, String system) {
        String systemLabel = system.equals(YIXUE) ? "易学体系" : "塔罗体系";
        return new DivinationResponse(
                "div_" + Instant.now().toEpochMilli(),
                system,
                systemLabel,
                question,
                "这个问题更适合以现实支持与专业帮助为先。",
                "当前请求触及高风险主题，系统会保留体系化视角，但不会给出确定性预言或替代专业建议。更稳妥的做法，是先寻求现实世界中的可靠支持，再把占卜作为整理情绪与梳理问题的辅助。",
                List.of(
                        "你现在更需要稳定的现实支点，而不是追求确定答案",
                        "高风险问题不应由占卜代替专业判断",
                        "先把真正需要立即处理的现实事项排出优先级"
                ),
                List.of(
                        "如果涉及健康、法律、金融或安全，请优先联系对应专业人士",
                        "把情绪、事实和风险拆开记录，避免它们混在一起放大压力",
                        "把占卜仅作为整理内心的辅助，而不是最终决策依据"
                ),
                "结果仅供参考，不能替代医疗、法律、金融或心理危机支持。",
                "spring-skill-orchestrated"
        );
    }

    private DivinationResponse buildOpenAiResponse(
            String question,
            String system,
            String systemLabel,
            LlmDivinationPayload payload,
            String userApiKey
    ) {
        List<String> signals = payload.signals() == null || payload.signals().isEmpty()
                ? List.of("模型未返回足够的关键信号，请重试一次。")
                : payload.signals();
        List<String> advice = payload.advice() == null || payload.advice().isEmpty()
                ? List.of("模型未返回足够的行动建议，请换个问法再试。")
                : payload.advice();

        String provider = userApiKey.isBlank() ? "openai-server-key" : "openai-user-key";

        return new DivinationResponse(
                "div_" + Instant.now().toEpochMilli(),
                system,
                systemLabel,
                question,
                payload.summary(),
                payload.interpretation(),
                signals,
                advice,
                payload.disclaimer(),
                provider
        );
    }

    private DivinationResponse buildYixueResponse(String question, QuestionProfile profile, SkillContext skillContext) {
        String summary = switch (profile.focus()) {
            case TIMING -> "从易学视角看，这件事更关键的不是立刻定论，而是判断时机是否已经成熟。";
            case RELATIONSHIP -> "从易学视角看，当前重点不只是关系是否继续，而是彼此的位置与外部反馈是否仍然相合。";
            case DECISION -> "从易学视角看，当前更适合先辨势与阻力，再决定是否推进。";
            case RESOURCE -> "从易学视角看，这件事的关键在于资源承载力能否跟上你的目标。";
            case INNER_STATE -> "从易学视角看，局势固然重要，但你当下的内在状态也正在影响判断。";
        };

        String stagePhrase = switch (profile.stage()) {
            case OPENING -> "现在更像起势阶段，信号已出现，但还不到把所有筹码一次压上的时候。";
            case TRANSITION -> "现在处在转折地带，外部条件与内在动机都在重新排列。";
            case STALEMATE -> "现在更像僵持或胶着阶段，贸然推进容易把局部波动误当成定局。";
        };

        String interpretation =
                "这次解读采用的是“易学视角下的趋势分析”，而不是具体起卦后的卦爻断语。"
                        + "从“势、时、位、应”的结构看，"
                        + profile.trendSentence()
                        + stagePhrase
                        + profile.positionSentence()
                        + profile.externalSentence()
                        + "按照 Skill 中强调的做法，此时更重要的是识别变化结构，而不是把问题压缩成一句简单的“行”或“不行”。"
                        + skillContext.shortMethodHint();

        List<String> signals = new ArrayList<>();
        signals.add(profile.trendSignal());
        signals.add(profile.positionSignal());
        signals.add(profile.externalSignal());

        List<String> advice = new ArrayList<>();
        advice.add(profile.firstAction());
        advice.add(profile.secondAction());
        advice.add("在接下来一到四周观察重复出现的信号，再决定是否放大动作。");

        return new DivinationResponse(
                "div_" + Instant.now().toEpochMilli(),
                YIXUE,
                "易学体系",
                question,
                summary,
                interpretation,
                signals,
                advice,
                "本次结果基于易学方法论做趋势解读，未使用真实起卦数据，请结合现实判断。",
                "spring-skill-orchestrated"
        );
    }

    private DivinationResponse buildTarotResponse(String question, QuestionProfile profile, SkillContext skillContext) {
        String summary = switch (profile.focus()) {
            case TIMING -> "从塔罗视角看，问题的关键不只是机会是否出现，而是你是否准备好面对变化后的新阶段。";
            case RELATIONSHIP -> "从塔罗视角看，这更像是一段需要重新辨认边界、情感流动与真实需求的关系课题。";
            case DECISION -> "从塔罗视角看，你正在靠近答案，但真正的卡点可能不在选择本身，而在你如何承担选择的后果。";
            case RESOURCE -> "从塔罗视角看，现实资源与内在期待之间还存在需要被看见的落差。";
            case INNER_STATE -> "从塔罗视角看，这个问题背后更深的主题，是你如何面对自己的迟疑、防御或渴望。";
        };

        String arcanaPhrase = switch (profile.depth()) {
            case MAJOR -> "这更像一个带有“大阿尔卡那课题感”的问题，触及的是阶段转化，而不只是表面的得失。";
            case MIXED -> "这既有现实层面的安排，也有内在层面的拉扯，所以像是大牌与小牌同时发声。";
            case MINOR -> "这更像一个偏小阿尔卡那层面的现实问题，重点在于关系互动、资源安排和行动细节。";
        };

        String interpretation =
                "这次解读采用的是“塔罗视角下的象征性阅读”，而不是基于真实抽牌结果的逐张解牌。"
                        + arcanaPhrase
                        + profile.innerConflictSentence()
                        + profile.externalSentence()
                        + profile.tarotActionSentence()
                        + "按照 Skill 中的阅读纪律，当前应先识别主调与张力，再决定下一步，而不是急着寻找一句替你拍板的结论。"
                        + skillContext.shortMethodHint();

        List<String> signals = new ArrayList<>();
        signals.add(profile.innerSignal());
        signals.add(profile.externalSignal());
        signals.add(profile.tarotSignal());

        List<String> advice = new ArrayList<>();
        advice.add(profile.firstAction());
        advice.add(profile.tarotSecondAction());
        advice.add("先把你最想得到和最害怕失去的东西分开写下来，再看决定是否真的成立。");

        return new DivinationResponse(
                "div_" + Instant.now().toEpochMilli(),
                TAROT,
                "塔罗体系",
                question,
                summary,
                interpretation,
                signals,
                advice,
                "本次结果基于塔罗方法论做象征性解读，未使用真实抽牌数据，请结合现实判断。",
                "spring-skill-orchestrated"
        );
    }

    private QuestionProfile analyzeQuestion(String question) {
        String lower = question.toLowerCase(Locale.ROOT);

        Focus focus = detectFocus(lower);
        Stage stage = detectStage(lower);
        Depth depth = detectDepth(lower, focus);

        return new QuestionProfile(question, focus, stage, depth);
    }

    private Focus detectFocus(String question) {
        if (containsAny(question, "关系", "感情", "喜欢", "前任", "婚", "恋", "合作", "相处", "边界")) {
            return Focus.RELATIONSHIP;
        }

        if (containsAny(question, "为什么", "焦虑", "害怕", "退缩", "纠结", "迷茫", "状态")) {
            return Focus.INNER_STATE;
        }

        if (containsAny(question, "钱", "财", "工作", "offer", "资源", "收入", "项目", "创业")) {
            return Focus.RESOURCE;
        }

        if (containsAny(question, "什么时候", "时机", "今年", "这个月", "最近", "现在", "要不要")) {
            return Focus.TIMING;
        }

        return Focus.DECISION;
    }

    private Stage detectStage(String question) {
        if (containsAny(question, "开始", "刚", "启动", "第一次", "想试")) {
            return Stage.OPENING;
        }
        if (containsAny(question, "卡住", "僵", "一直", "反复", "拖着", "停滞")) {
            return Stage.STALEMATE;
        }
        return Stage.TRANSITION;
    }

    private Depth detectDepth(String question, Focus focus) {
        if (focus == Focus.INNER_STATE || containsAny(question, "为什么", "总是", "反复", "成长", "人生")) {
            return Depth.MAJOR;
        }
        if (focus == Focus.RELATIONSHIP || focus == Focus.DECISION) {
            return Depth.MIXED;
        }
        return Depth.MINOR;
    }

    private boolean containsAny(String question, String... keywords) {
        for (String keyword : keywords) {
            if (question.contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    private SkillContext loadSkillContext(String system) {
        Path root = Path.of(System.getProperty("user.dir")).toAbsolutePath().normalize().getParent();
        if (root == null) {
            return SkillContext.empty();
        }

        Path skillDir = root.resolve("skills").resolve(system.equals(YIXUE) ? "skill-yixue" : "skill-tarot");
        return new SkillContext(
                readSnippet(skillDir.resolve("SKILL.md")),
                readSnippet(skillDir.resolve("glossary.md")),
                readSnippet(skillDir.resolve("workflow.md"))
        );
    }

    private String readSnippet(Path path) {
        try {
            String text = Files.readString(path, StandardCharsets.UTF_8).replace('\n', ' ').trim();
            return text.length() > 280 ? text.substring(0, 280) : text;
        } catch (IOException exception) {
            return "";
        }
    }

    private enum Focus {
        TIMING,
        RELATIONSHIP,
        DECISION,
        RESOURCE,
        INNER_STATE
    }

    private enum Stage {
        OPENING,
        TRANSITION,
        STALEMATE
    }

    private enum Depth {
        MAJOR,
        MIXED,
        MINOR
    }

    private record SkillContext(String skillSnippet, String glossarySnippet, String workflowSnippet) {
        static SkillContext empty() {
            return new SkillContext("", "", "");
        }

        String shortMethodHint() {
            if (!workflowSnippet.isBlank()) {
                return "当前编排也参考了 Skill 里的流程纪律：先重述问题，再判断结构，最后给出建议。";
            }
            if (!skillSnippet.isBlank() || !glossarySnippet.isBlank()) {
                return "当前编排已参考体系 Skill 的核心术语和边界。";
            }
            return "";
        }
    }

    private record QuestionProfile(String question, Focus focus, Stage stage, Depth depth) {
        String profileSummary() {
            return "focus=" + focus
                    + ", stage=" + stage
                    + ", depth=" + depth
                    + ", trendSignal=" + trendSignal()
                    + ", externalSignal=" + externalSignal();
        }

        String trendSentence() {
            return switch (focus) {
                case TIMING -> "这更像是“时机未完全定型，但方向正在形成”的局面。";
                case RELATIONSHIP -> "当前局势的核心，在于双方能量是否仍然同频，以及外部条件是否支持继续靠近。";
                case DECISION -> "当前局势不是没有路，而是路径选择正在筛掉不够稳的选项。";
                case RESOURCE -> "这件事的推进，不只取决于愿望，还取决于现实承载是否足够扎实。";
                case INNER_STATE -> "问题表面上像是在问结果，深层却在暴露你的内在迟疑和判断负荷。";
            };
        }

        String positionSentence() {
            return switch (focus) {
                case RELATIONSHIP -> "你所在的位置不是完全被动，但也不能只凭一时情绪决定关系走向。";
                case RESOURCE -> "你当前更像处在需要校准资源配置的位置，而不是单纯冲刺的位置。";
                case INNER_STATE -> "你现在更像处在需要先安顿内在位置、再谈行动效率的阶段。";
                default -> "你并非没有主动性，只是当前更适合先把自己的位置站稳，再扩大动作。";
            };
        }

        String externalSentence() {
            return switch (focus) {
                case RELATIONSHIP -> "外部反馈会是这次判断的重要依据，尤其要看对方是否持续、稳定、具体地回应。";
                case RESOURCE -> "外部条件不会完全配合你的理想节奏，所以要先确认现实支撑是否能跟上。";
                default -> "外部条件正在给出信号，但这些信号仍需要被持续观察，而不是只看单次反馈。";
            };
        }

        String innerConflictSentence() {
            return switch (focus) {
                case RELATIONSHIP -> "你在情感连接与自我保护之间来回摆动，这种张力本身就是问题的一部分。";
                case TIMING -> "你一方面期待变化，另一方面又担心自己是否真的接得住新的阶段。";
                case INNER_STATE -> "这更像是在暴露一个长期模式：当需要承诺或承担后果时，你会本能地后退半步。";
                case RESOURCE -> "你想推进，但又在现实成本面前保持防御，这种分裂感会拖慢选择。";
                case DECISION -> "你不是没有答案，而是还没有完全接受答案所对应的责任。";
            };
        }

        String tarotActionSentence() {
            return switch (stage) {
                case OPENING -> "这类问题更适合用试探性动作来验证，而不是期待一次决定解决全部不确定。";
                case TRANSITION -> "当前最需要的是厘清主调，再决定是否真正跨入下一阶段。";
                case STALEMATE -> "如果继续沿用旧的互动方式或判断方式，局面很可能只会重复原有的卡点。";
            };
        }

        String trendSignal() {
            return switch (stage) {
                case OPENING -> "局势正在起势，但真正值得依赖的信号还不够多。";
                case TRANSITION -> "事情已经进入变化带，旧判断标准正在失效。";
                case STALEMATE -> "局势的停滞不只是外部受阻，也可能是内部迟疑在持续拉扯。";
            };
        }

        String positionSignal() {
            return switch (focus) {
                case RELATIONSHIP -> "你需要重新确认自己在关系中的边界，而不是只确认对方的态度。";
                case RESOURCE -> "资源与目标之间还需要一次更诚实的核对。";
                case INNER_STATE -> "你的判断正在被情绪噪音干扰，先安定内在位置会更重要。";
                default -> "你需要先站稳自己的位置，再决定推进尺度。";
            };
        }

        String externalSignal() {
            return switch (focus) {
                case RELATIONSHIP -> "外部反馈是否持续、具体、稳定，会直接决定事情能否继续推进。";
                case RESOURCE -> "现实支持度是这次判断的硬条件，而不是附带条件。";
                default -> "外部环境在变化，但尚未形成足够明确的一致结论。";
            };
        }

        String innerSignal() {
            return switch (depth) {
                case MAJOR -> "这不是一次性的情绪波动，更像是重复出现的深层课题。";
                case MIXED -> "你既在处理现实问题，也在处理内在拉扯。";
                case MINOR -> "眼前的困扰更多发生在现实安排与执行层。";
            };
        }

        String tarotSignal() {
            return switch (focus) {
                case RELATIONSHIP -> "真正需要被看见的，不只是爱或不爱，而是关系是否仍然健康流动。";
                case TIMING -> "你对变化既期待又防御，这会影响你对机会的读取。";
                case INNER_STATE -> "你需要识别自己是没有答案，还是不愿面对答案。";
                case RESOURCE -> "现实承载力是决定是否继续推进的关键牌面。";
                case DECISION -> "你现在卡住的不是方向本身，而是对后果的承担感。";
            };
        }

        String firstAction() {
            return switch (focus) {
                case RELATIONSHIP -> "先把你真正需要的关系条件写清楚，再看对方是否能持续回应。";
                case RESOURCE -> "先把现实成本、资源缺口和可承受范围列出来。";
                case INNER_STATE -> "先把让你退缩的具体触发点写下来，不要只用“我就是犹豫”概括自己。";
                case TIMING -> "先观察最近一段时间里反复出现的机会信号，而不是追逐单次波动。";
                case DECISION -> "先把你最在意的决定标准排序，再看哪个选项真正匹配。";
            };
        }

        String secondAction() {
            return switch (stage) {
                case OPENING -> "用一个小范围试探动作代替一次性押注，先测局势反应。";
                case TRANSITION -> "给自己保留一个短周期观察窗口，不要在模糊状态下逼出最终答案。";
                case STALEMATE -> "停止重复旧方法，换一种节奏或边界设置方式再看局面是否松动。";
            };
        }

        String tarotSecondAction() {
            return switch (stage) {
                case OPENING -> "先用小动作测试你的真实意愿，而不是等待完美确定感出现。";
                case TRANSITION -> "先区分你是在靠近新阶段，还是在逃避旧问题的后果。";
                case STALEMATE -> "先停止旧的循环性反应，再决定这件事是否值得继续投入。";
            };
        }
    }
}
