package com.example.data.repository

import com.example.data.model.AiCapabilityMode
import com.example.data.model.AppLanguage
import com.example.data.model.ChatAttachment
import com.example.data.model.ChatMessage
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

sealed interface AiStreamEvent {
    data class Token(val accumulatedText: String) : AiStreamEvent
    data class Completed(val fullText: String, val isSamplePreview: Boolean) : AiStreamEvent
}

/**
 * Single AI gateway interface for MAVI AI.
 * Currently backed by [PlaceholderAiRepository] because Firebase AI Logic was declined.
 * Connect Firebase AI Logic (`Firebase.ai`) to replace the preview implementation with live Gemini streaming.
 */
interface AiRepository {
    val isLiveAiConnected: Boolean

    fun streamResponse(
        prompt: String,
        history: List<ChatMessage>,
        language: AppLanguage,
        capability: AiCapabilityMode,
        attachments: List<ChatAttachment>
    ): Flow<AiStreamEvent>
}

class PlaceholderAiRepository : AiRepository {
    override val isLiveAiConnected: Boolean = false

    override fun streamResponse(
        prompt: String,
        history: List<ChatMessage>,
        language: AppLanguage,
        capability: AiCapabilityMode,
        attachments: List<ChatAttachment>
    ): Flow<AiStreamEvent> = flow {
        val fullResponse = buildSampleResponse(
            prompt = prompt,
            historyCount = history.size,
            language = language,
            capability = capability,
            attachments = attachments
        )

        val chunks = tokenizeForStreaming(fullResponse)
        val buffer = StringBuilder()
        for (chunk in chunks) {
            buffer.append(chunk)
            emit(AiStreamEvent.Token(buffer.toString()))
            delay(26L)
        }
        emit(AiStreamEvent.Completed(fullResponse, isSamplePreview = true))
    }

    private fun tokenizeForStreaming(text: String): List<String> {
        val tokens = mutableListOf<String>()
        var i = 0
        while (i < text.length) {
            val end = (i + 5).coerceAtMost(text.length)
            tokens.add(text.substring(i, end))
            i = end
        }
        return tokens
    }

    private fun containsDevanagari(text: String): Boolean =
        text.any { ch -> ch in '\u0900'..'\u097F' }

    private fun buildSampleResponse(
        prompt: String,
        historyCount: Int,
        language: AppLanguage,
        capability: AiCapabilityMode,
        attachments: List<ChatAttachment>
    ): String {
        val useHindi = when (language) {
            AppLanguage.HINDI -> true
            AppLanguage.ENGLISH -> false
            AppLanguage.AUTO -> containsDevanagari(prompt) ||
                prompt.contains("hindi", ignoreCase = true) ||
                prompt.contains("हिन्दी") ||
                prompt.contains("हिंदी")
        }

        val attachmentNote = if (attachments.isNotEmpty()) {
            val names = attachments.joinToString(", ") { it.displayName }
            if (useHindi) {
                "\n\n📎 **संलग्न फ़ाइलें:** $names (लाइव मल्टीमॉडल विश्लेषण के लिए Firebase AI Logic आवश्यक है)"
            } else {
                "\n\n📎 **Attachments noted:** $names (Enable Firebase AI Logic for live multimodal vision & file analysis)"
            }
        } else {
            ""
        }

        val lower = prompt.lowercase()
        val isCeoQuery = listOf(
            "ceo", "founder", "owner", "creator", "who made", "who built",
            "who created", "gurjar", "shiva", "augarpur", "mavi ai",
            "सीईओ", "संस्थापक", "मालिक", "किसने बनाया", "शिवा", "गुर्जर", "औगरपुर"
        ).any { it in lower }

        val inferredMode = when {
            capability != AiCapabilityMode.GENERAL -> capability
            "code" in lower || "kotlin" in lower || "python" in lower || "html" in lower || "bug" in lower -> AiCapabilityMode.CODE
            "translate" in lower || "अनुवाद" in lower -> AiCapabilityMode.TRANSLATE
            "solve" in lower || "math" in lower || "equation" in lower || "गणित" in lower || "=" in lower -> AiCapabilityMode.MATH
            "story" in lower || "essay" in lower || "article" in lower || "कहानी" in lower || "निबंध" in lower -> AiCapabilityMode.WRITING
            "summarize" in lower || "summary" in lower || "सारांश" in lower -> AiCapabilityMode.SUMMARIZE
            "idea" in lower || "brainstorm" in lower || "आइडिया" in lower -> AiCapabilityMode.IDEAS
            "study" in lower || "homework" in lower || "newton" in lower || "होमवर्क" in lower -> AiCapabilityMode.EDUCATION
            else -> AiCapabilityMode.GENERAL
        }

        val header = if (useHindi) {
            "**[नमूना AI पूर्वावलोकन — लाइव Gemini के लिए Firebase आवश्यक है]**\n\n"
        } else {
            "**[Sample AI Preview — Firebase Required for Live Gemini]**\n\n"
        }

        if (isCeoQuery && inferredMode == AiCapabilityMode.GENERAL) {
            val ceoReply = if (useHindi) {
                """**MAVI AI** के सीईओ (CEO) और संस्थापक **गुर्जर शिवा मावी (GURJAR SHIVA MAVI)** हैं, जो **औगरपुर (AUGARPUR)** से हैं।

• **ऐप का नाम:** MAVI AI – आपका व्यक्तिगत AI सहायक
• **CEO एवं संस्थापक:** GURJAR SHIVA MAVI (from AUGARPUR)
• **मुख्य विशेषताएं:** अंग्रेज़ी और हिन्दी (Bilingual) सपोर्ट, रियल-टाइम स्ट्रीमिंग, कोडिंग, गणित, लेखन और सुरक्षित चैट इतिहास।"""
            } else {
                """The CEO and Founder of **MAVI AI** is **GURJAR SHIVA MAVI** from **AUGARPUR**.

• **Product:** MAVI AI – Your Personal AI Assistant
• **CEO & Founder:** GURJAR SHIVA MAVI (from AUGARPUR)
• **Mission:** Delivering fast, intelligent bilingual (English & Hindi) AI assistance for knowledge, coding, education, writing, and productivity."""
            }
            return header + ceoReply + attachmentNote
        }

        val body = when (inferredMode) {
            AiCapabilityMode.CODE -> if (useHindi) {
                """आपके अनुरोध के लिए एक स्वच्छ **Kotlin Coroutines** नमूना कोड यहाँ है:

```kotlin
suspend fun fetchAssistantReply(query: String): Result<String> = runCatching {
    require(query.isNotBlank()) { "Prompt cannot be empty" }
    "MAVI AI response for: ${'$'}query"
}
```

• **मुख्य बिंदु:** `Result` का उपयोग त्रुटियों को सुरक्षित रूप से संभालता है।
• **वार्तालाप संदर्भ:** इस सत्र में $historyCount पिछले संदेश सहेजे गए हैं।"""
            } else {
                """Here is a clean, production-style **Kotlin** sample illustrating your request:

```kotlin
suspend fun fetchAssistantReply(query: String): Result<String> = runCatching {
    require(query.isNotBlank()) { "Prompt cannot be empty" }
    // Connect Firebase AI Logic here for live Gemini streaming
    "MAVI AI response for: ${'$'}query"
}
```

• **Key takeaway:** Wrapping async operations in `runCatching` keeps UI state predictable.
• **Context:** $historyCount prior messages in this conversation were tracked."""
            }

            AiCapabilityMode.MATH -> if (useHindi) {
                """**चरण-दर-चरण गणित समाधान (नमूना):**

1. **समीकरण पहचानें:** दिए गए प्रश्न `"${prompt.take(60)}"` के पदों को व्यवस्थित करें।
2. **सरलीकरण:** समान पदों (like terms) को एक तरफ ले जाएं।
3. **अंतिम सत्यापन:** प्राप्त मान को मूल समीकरण में रखकर जांचें।

> उदाहरण के लिए, यदि `3x + 7 = 22`, तो `3x = 15`, इसलिए **`x = 5`**।"""
            } else {
                """**Step-by-Step Math Breakdown (Sample):**

1. **Identify the expression:** Parse `"${prompt.take(60)}"` into known coefficients and variables.
2. **Isolate & factor:** For example, solving `2x² - 5x - 3 = 0` factors into `(2x + 1)(x - 3) = 0`.
3. **Solutions:** `x = -0.5` or `x = 3`.

Connect Firebase AI Logic to solve arbitrary equations dynamically."""
            }

            AiCapabilityMode.TRANSLATE -> if (useHindi) {
                """**द्विभाषी अनुवाद (अंग्रेज़ी ↔ हिन्दी) नमूना:**

• **मूल पाठ:** "${prompt.take(100)}"
• **अनुवाद पूर्वावलोकन:** "ज्ञान और तकनीक जिज्ञासु मन को एक बेहतर भविष्य बनाने की शक्ति देते हैं।"

लाइव सटीक अनुवाद के लिए Firebase AI Logic सक्षम करें।"""
            } else {
                """**Bilingual Translation (English ↔ Hindi) Sample:**

• **Input:** "${prompt.take(100)}"
• **Sample Translation:** "प्रौद्योगिकी जिज्ञासु मन को एक बेहतर कल बनाने की शक्ति देती है।" *(Technology empowers curious minds to build a better tomorrow.)*

Enable Firebase AI Logic for instant live translations across any text."""
            }

            AiCapabilityMode.WRITING -> if (useHindi) {
                """**रचनात्मक लेखन पूर्वावलोकन:**

**शीर्षक:** *तकनीक और मानव कल्पना का संगम*

जब जिज्ञासा को सही मार्गदर्शन मिलता है, तो सीखना केवल याद करने तक सीमित नहीं रहता—वह सृजन बन जाता है। आधुनिक AI सहायक छात्रों, लेखकों और निर्माताओं को अपने विचारों को स्पष्ट आकार देने में मदद करते हैं।

• **सारांश:** स्पष्ट विचार + निरंतर अभ्यास = प्रभावशाली लेखन।"""
            } else {
                """**Creative Writing Preview:**

**The Quiet Spark of Curiosity**

Every great breakthrough begins as a simple question whispered into the dark. When intelligent tools meet human empathy and discipline, complex ideas transform into stories that inspire, teach, and connect communities across languages.

• **Tone:** Warm, clear, and structured for readers."""
            }

            AiCapabilityMode.SUMMARIZE -> if (useHindi) {
                """**संक्षिप्त सारांश (नमूना बिंदु):**

• **मुख्य विचार:** विषय का केंद्र बिंदु स्पष्टता और दक्षता बढ़ाना है।
• **लाभ:** समय की बचत और जटिल जानकारी की त्वरित समझ।
• **अगला कदम:** लाइव टेक्स्ट सारांश के लिए Firebase AI Logic कनेक्ट करें।"""
            } else {
                """**Executive Summary (Sample):**

• **Core Insight:** Distilling long text highlights actionable decisions without noise.
• **Key Benefits:** Faster comprehension, structured takeaways, and bilingual clarity.
• **Next Step:** Connect Firebase AI Logic to summarize any pasted article or document."""
            }

            AiCapabilityMode.IDEAS -> if (useHindi) {
                """**5 रचनात्मक विचार (नमूना):**

1. **द्विभाषी स्टडी बडी:** अंग्रेज़ी और हिन्दी में तुरंत नोट्स और क्विज़।
2. **कैंपस प्रोजेक्ट प्लानर:** टीम असाइनमेंट और समय-सीमा ट्रैकर।
3. **वॉइस जर्नल:** बोलकर दैनिक विचार और कार्य सहेजें।
4. **स्मार्ट बजट साथी:** छात्रों के दैनिक खर्च का सरल विश्लेषण।
5. **कोड स्निपेट लाइब्रेरी:** त्वरित उदाहरणों के साथ ऑफ़लाइन अभ्यास।"""
            } else {
                """**5 Creative Ideas (Sample):**

1. **Bilingual Study Companion:** Instant notes & flashcards in both English and Hindi.
2. **Voice-First Daily Journal:** Capture ideas hands-free with automatic topic tags.
3. **Smart Campus Planner:** Organize deadlines, lab prep, and group milestones.
4. **Code Pattern Vault:** Searchable Kotlin & Python snippets for rapid prototyping.
5. **Eco Habit Tracker:** Gamified daily sustainability challenges for students."""
            }

            AiCapabilityMode.EDUCATION -> if (useHindi) {
                """**अध्ययन नोट्स पूर्वावलोकन:**

• **प्रथम नियम (जड़त्व):** कोई वस्तु अपनी विराम या समान गति की अवस्था में तब तक बनी रहती है जब तक उस पर कोई बाहरी बल न लगे।
• **द्वितीय नियम (`F = m × a`):** बल, द्रव्यमान और त्वरण के गुणनफल के बराबर होता है।
• **तृतीय नियम:** प्रत्येक क्रिया की बराबर और विपरीत प्रतिक्रिया होती है।"""
            } else {
                """**Study Notes Preview:**

• **First Law (Inertia):** An object stays at rest or in uniform motion unless acted on by a net external force.
• **Second Law (`F = m × a`):** Force equals mass multiplied by acceleration.
• **Third Law:** Every action has an equal and opposite reaction."""
            }

            AiCapabilityMode.GENERAL -> if (useHindi) {
                """नमस्ते! मैं **MAVI AI** हूँ — आपका व्यक्तिगत AI सहायक (CEO: **GURJAR SHIVA MAVI**, **AUGARPUR**)।

आपने पूछा: *"${prompt.take(120)}"*

यह **ऑफ़लाइन पूर्वावलोकन मोड** में चल रहा एक नमूना उत्तर है ताकि आप चैट स्ट्रीमिंग, इतिहास सहेजना, कॉपी/शेयर और द्विभाषी (हिन्दी + अंग्रेज़ी) इंटरफ़ेस का अनुभव कर सकें। लाइव Gemini उत्तरों के लिए AI Studio में Firebase सक्षम करें।"""
            } else {
                """Hello! I'm **MAVI AI – Your Personal AI Assistant** (CEO: **GURJAR SHIVA MAVI** from **AUGARPUR**).

You asked: *"${prompt.take(120)}"*

This is a **locally simulated sample response** demonstrating real-time streaming, bilingual Hindi/English support, message actions (copy, share, regenerate, delete), and automatic conversation history saving. Enable Firebase AI Logic in AI Studio anytime to connect live Gemini models."""
            }
        }

        return header + body + attachmentNote
    }
}
