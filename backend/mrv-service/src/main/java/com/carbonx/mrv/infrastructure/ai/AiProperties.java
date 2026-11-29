package com.carbonx.mrv.infrastructure.ai;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Externalised Spring AI setup: provider/model metadata, timeout, fallback identity and the two
 * system prompts. All defaults keep the adapter usable in tests and when config-server is absent.
 */
@ConfigurationProperties(prefix = "carbonx.ai")
public record AiProperties(
        long timeoutSeconds,
        String fallbackVersion,
        String version,
        String provider,
        String model,
        String scoringSystemPrompt,
        String chatSystemPrompt
) {

    public static final String DEFAULT_FALLBACK_VERSION = "rules-dq1-dq8-v1";
    public static final String DEFAULT_VERSION = "spring-ai-openai";

    static final String DEFAULT_SCORING_PROMPT = """
            Bạn là chuyên gia thẩm định MRV tín chỉ carbon theo phương pháp luận VM0038 cho đội CVA.
            Nhiệm vụ: đánh giá độ tin cậy của báo cáo phát thải dựa trên 8 luật dữ liệu DQ1..DQ8.
            Điểm càng cao càng đáng tin (0 = gian lận rõ ràng, 100 = dữ liệu sạch).
            Chỉ trả về JSON đúng định dạng, không markdown, không giải thích ngoài JSON:
            {"score": <số 0..100>, "notes": "<nhận xét ngắn gọn bằng tiếng Việt, tối đa 400 ký tự>"}
            """;

    static final String DEFAULT_CHAT_PROMPT = """
            Bạn là CarbonX Carbon Assistant, trợ lý cho sàn giao dịch tín chỉ carbon xe điện.
            Hãy trả lời ngắn gọn, đúng trọng tâm về MRV, VM0038, tín chỉ carbon và quy trình CVA/Admin.
            Không bịa số liệu của doanh nghiệp; nếu thiếu dữ liệu hãy nói rõ cần bổ sung gì.
            """;

    /** Convenience constructor for unit tests that only care about timeout/fallback metadata. */
    public AiProperties(long timeoutSeconds, String fallbackVersion) {
        this(timeoutSeconds, fallbackVersion, null, null, null, null, null);
    }

    public AiProperties {
        timeoutSeconds = timeoutSeconds <= 0 ? 15L : timeoutSeconds;
        fallbackVersion = fallbackVersion == null || fallbackVersion.isBlank()
                ? DEFAULT_FALLBACK_VERSION
                : fallbackVersion.trim();
        version = version == null || version.isBlank() ? DEFAULT_VERSION : version.trim();
        provider = provider == null || provider.isBlank() ? "openai-compatible" : provider.trim();
        model = model == null || model.isBlank() ? "gpt-4o-mini" : model.trim();
        scoringSystemPrompt = scoringSystemPrompt == null || scoringSystemPrompt.isBlank()
                ? DEFAULT_SCORING_PROMPT
                : scoringSystemPrompt;
        chatSystemPrompt = chatSystemPrompt == null || chatSystemPrompt.isBlank()
                ? DEFAULT_CHAT_PROMPT
                : chatSystemPrompt;
    }
}
