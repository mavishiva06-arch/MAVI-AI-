package com.example.data.model

enum class ThemeMode(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System")
}

enum class AppLanguage(val code: String, val displayName: String, val badge: String) {
    AUTO("auto", "Auto (EN / हिं)", "Auto"),
    ENGLISH("en", "English", "EN"),
    HINDI("hi", "हिन्दी (Hindi)", "हिं");

    companion object {
        fun fromCode(code: String): AppLanguage =
            entries.firstOrNull { it.code == code } ?: AUTO
    }
}

enum class AiCapabilityMode(
    val title: String,
    val hindiTitle: String,
    val description: String,
    val samplePromptEn: String,
    val samplePromptHi: String
) {
    GENERAL(
        title = "Knowledge & Q&A",
        hindiTitle = "सामान्य ज्ञान",
        description = "Ask anything in English or Hindi",
        samplePromptEn = "Explain how quantum computing works in simple terms.",
        samplePromptHi = "क्वांटम कंप्यूटिंग क्या है? सरल शब्दों में समझाएं।"
    ),
    WRITING(
        title = "Stories & Essays",
        hindiTitle = "कहानी और निबंध",
        description = "Craft essays, articles & creative stories",
        samplePromptEn = "Write a short inspiring essay on the future of AI in education.",
        samplePromptHi = "शिक्षा के क्षेत्र में AI के भविष्य पर एक संक्षिप्त निबंध लिखें।"
    ),
    CODE(
        title = "Programming Code",
        hindiTitle = "कोडिंग सहायता",
        description = "Generate clean Kotlin, Python & Web code",
        samplePromptEn = "Write a clean Kotlin Coroutines example for fetching data safely.",
        samplePromptHi = "Kotlin में एक clean API fetch function का उदाहरण लिखें।"
    ),
    TRANSLATE(
        title = "Translate EN ↔ हिं",
        hindiTitle = "भाषा अनुवाद",
        description = "Translate smoothly between English & Hindi",
        samplePromptEn = "Translate to Hindi: Technology empowers curious minds to build a better tomorrow.",
        samplePromptHi = "इसका अंग्रेज़ी में अनुवाद करें: ज्ञान ही सबसे बड़ी शक्ति है जो भविष्य बदल सकती है।"
    ),
    MATH(
        title = "Math Solver",
        hindiTitle = "गणित समाधान",
        description = "Step-by-step algebra, calculus & arithmetic",
        samplePromptEn = "Solve step-by-step: 2x² - 5x - 3 = 0",
        samplePromptHi = "चरण-दर-चरण हल करें: यदि 3x + 7 = 22, तो x का मान ज्ञात करें।"
    ),
    EDUCATION(
        title = "Homework Help",
        hindiTitle = "पढ़ाई और होमवर्क",
        description = "Study notes, science concepts & exam prep",
        samplePromptEn = "Create quick revision notes on Newton's three laws of motion.",
        samplePromptHi = "न्यूटन के गति के तीन नियमों पर संक्षिप्त अध्ययन नोट्स बनाएं।"
    ),
    IDEAS(
        title = "Creative Ideas",
        hindiTitle = "रचनात्मक विचार",
        description = "Brainstorm projects, startups & content",
        samplePromptEn = "Give me 5 innovative mobile app ideas for students in India.",
        samplePromptHi = "छात्रों के लिए 5 उपयोगी मोबाइल ऐप आइडिया सुझाएं।"
    ),
    SUMMARIZE(
        title = "Summarize Text",
        hindiTitle = "सारांश बनाएं",
        description = "Distill long articles into key bullet points",
        samplePromptEn = "Summarize the key benefits of renewable energy in 4 bullet points.",
        samplePromptHi = "नवीकरणीय ऊर्जा के प्रमुख लाभों का 4 बिंदुओं में सारांश दें।"
    )
}

data class ChatAttachment(
    val uriString: String,
    val displayName: String,
    val isImage: Boolean
)

data class UserProfile(
    val id: String,
    val username: String,
    val email: String,
    val avatarUri: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

data class Conversation(
    val id: String,
    val userId: String,
    val title: String,
    val languageCode: String,
    val createdAt: Long,
    val updatedAt: Long
)

data class ChatMessage(
    val id: String,
    val conversationId: String,
    val role: MessageRole,
    val content: String,
    val attachments: List<ChatAttachment> = emptyList(),
    val isSamplePreview: Boolean = true,
    val createdAt: Long
)

enum class MessageRole(val raw: String) {
    USER("user"),
    ASSISTANT("assistant");

    companion object {
        fun fromRaw(raw: String): MessageRole =
            entries.firstOrNull { it.raw == raw } ?: USER
    }
}
