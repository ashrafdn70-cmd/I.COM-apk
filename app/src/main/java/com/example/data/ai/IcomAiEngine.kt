package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.local.AppLanguage
import com.example.data.local.ResponseStyle
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "IcomAiEngine"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

enum class ImageStylePreset(val label: String, val labelAr: String, val promptSuffix: String) {
    REALISTIC("Realistic", "واقعي", "photorealistic, ultra detailed, natural lighting, 8k lens"),
    ANIME("Anime", "أنمي", "high quality anime illustration, crisp cel shading, expressive colors"),
    CINEMATIC("Cinematic", "سينمائي", "cinematic film still, dramatic lighting, shallow depth of field"),
    CHARACTER("Character", "شخصيات", "detailed character concept art, dynamic pose, studio lighting"),
    NATURE("Nature", "طبيعة", "breathtaking landscape photography, vivid natural atmosphere"),
    FANTASY("Fantasy", "خيال", "epic fantasy art, atmospheric magic, rich detail"),
    PRODUCT("Product", "منتجات", "clean studio product design photography, sleek minimalism"),
    LOGO("Logo", "شعارات", "clean modern vector logo design, balanced geometry, crisp edges"),
    ARCHITECTURE("Architecture", "مباني", "architectural visualization, modern structure, balanced perspective"),
    ILLUSTRATION("Illustration", "رسم توضيحي", "editorial digital illustration, clean composition")
}

enum class ImageAspectOption(val label: String, val ratio: AspectRatio) {
    SQUARE("1:1", AspectRatio.SQUARE_1x1),
    LANDSCAPE("16:9", AspectRatio.LANDSCAPE_16x9),
    PORTRAIT("9:16", AspectRatio.PORTRAIT_9x16),
    CLASSIC("4:3", AspectRatio.LANDSCAPE_4x3)
}

enum class ImageSizeOption(val label: String, val size: ImageSize) {
    SIZE_1K("1K (1024px)", ImageSize.SIZE_1K),
    SIZE_2K("2K (2048px)", ImageSize.SIZE_2K)
}

data class AiConversationContext(
    val userFirstName: String?,
    val userLastName: String?,
    val userBio: String?,
    val isGuest: Boolean,
    val language: AppLanguage,
    val responseStyle: ResponseStyle,
    val memories: List<String>,
    val projectName: String?,
    val projectInstructions: String?,
    val reasonMode: Boolean,
    val searchSources: List<SearchSource>
)

data class ChatHistoryTurn(
    val role: String, // "user" or "model"
    val text: String
)

data class AttachedPayload(
    val displayName: String,
    val mimeType: String,
    val bitmap: Bitmap? = null,
    val extractedText: String? = null,
    val rawBytes: ByteArray? = null
)

class IcomAiEngine {

    private fun createChatModel(
        modelName: String,
        level: ThinkingLevel,
        systemPrompt: String
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = content { text(systemPrompt) }
    )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun streamReply(
        userMessage: String,
        history: List<ChatHistoryTurn>,
        context: AiConversationContext,
        attachment: AttachedPayload? = null
    ): Flow<String> = flow {
        val systemPrompt = buildSystemInstruction(context)
        val primaryLevel = if (context.reasonMode) ThinkingLevel.MEDIUM else ThinkingLevel.LOW
        val primaryModel = createChatModel("gemini-4-hydrogen", primaryLevel, systemPrompt)
        val fallbackModel = createChatModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, systemPrompt)

        val sdkHistory: List<Content> = history.takeLast(20).map { turn ->
            content(role = turn.role) { text(turn.text) }
        }

        val finalPromptText = buildUserTurnText(userMessage, context, attachment)
        val promptContent: Content = content("user") {
            attachment?.bitmap?.let { bmp -> image(bmp) }
            if (attachment?.bitmap == null && attachment?.rawBytes != null && attachment.mimeType == "application/pdf") {
                inlineData(attachment.rawBytes, "application/pdf")
            }
            text(finalPromptText)
        }

        val accumulated = StringBuilder()
        runWithFallback(primaryModel, fallbackModel) { model ->
            accumulated.clear()
            val chat = model.startChat(history = sdkHistory)
            chat.sendMessageStream(promptContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    emit(accumulated.toString())
                }
            }
        }
        if (accumulated.isBlank()) {
            throw IllegalStateException("I.COM received an empty response from the AI engine.")
        }
    }

    suspend fun generateImage(
        prompt: String,
        style: ImageStylePreset,
        aspectOption: ImageAspectOption,
        sizeOption: ImageSizeOption
    ): Bitmap {
        val fullPrompt = "${prompt.trim()}, ${style.promptSuffix}"
        val imageModel = Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
                imageConfig = ImageConfig.builder()
                    .setAspectRatio(aspectOption.ratio)
                    .setImageSize(sizeOption.size)
                    .build()
            }
        )
        return withTimeout(IMAGE_TIMEOUT_MS) {
            val response = imageModel.generateContent(fullPrompt)
            val imagePart = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()
            imagePart?.image ?: throw IllegalStateException("No image was returned by the model.")
        }
    }

    private fun buildUserTurnText(
        userMessage: String,
        context: AiConversationContext,
        attachment: AttachedPayload?
    ): String {
        val sb = StringBuilder()
        if (attachment != null && !attachment.extractedText.isNullOrBlank()) {
            sb.append("[Attached File: ").append(attachment.displayName).append("]\n")
            sb.append(attachment.extractedText.take(12000)).append("\n\n")
        } else if (attachment != null) {
            sb.append("[Attached File: ").append(attachment.displayName)
                .append(" (${attachment.mimeType})]\n\n")
        }

        if (context.searchSources.isNotEmpty()) {
            sb.append("[Live Web Search Context — cite relevant sources with markdown links]:\n")
            context.searchSources.forEachIndexed { idx, src ->
                sb.append("${idx + 1}. ${src.title}\n   Snippet: ${src.snippet}\n   URL: ${src.url}\n")
            }
            sb.append("\n")
        }

        if (context.reasonMode) {
            sb.append("[Reason Mode Active: Provide deep, structured analytical reasoning and step-by-step clarity.]\n")
        }

        sb.append(userMessage)
        return sb.toString()
    }

    private fun buildSystemInstruction(ctx: AiConversationContext): String {
        val styleGuidance = when (ctx.responseStyle) {
            ResponseStyle.DEFAULT -> "Natural, intelligent, calm, confident, adaptable to user tone."
            ResponseStyle.FRIENDLY -> "Warm, approachable, encouraging, and conversational."
            ResponseStyle.PROFESSIONAL -> "Structured, executive, crisp, and formal."
            ResponseStyle.CONCISE -> "Direct, brief, and high-signal without filler."
            ResponseStyle.DETAILED -> "Comprehensive, structured with clear headings, lists, and thorough examples."
        }

        val defaultLang = when (ctx.language) {
            AppLanguage.ARABIC -> "Arabic"
            AppLanguage.ENGLISH -> "English"
            AppLanguage.FRENCH -> "French"
        }

        val userProfileBlock = if (!ctx.isGuest && !ctx.userFirstName.isNullOrBlank()) {
            val fullName = listOfNotNull(ctx.userFirstName, ctx.userLastName?.takeIf { it.isNotBlank() }).joinToString(" ")
            val bioLine = if (!ctx.userBio.isNullOrBlank()) "\nUser Bio: ${ctx.userBio}" else ""
            "Authenticated User Name: $fullName$bioLine\nGreet or address them naturally when appropriate without repeating their name in every single message."
        } else {
            "User Mode: Guest (do not demand registration; give helpful, natural greetings)."
        }

        val memoryBlock = if (ctx.memories.isNotEmpty()) {
            "\nSaved Long-Term User Memories (use naturally without sounding creepy):\n" +
                ctx.memories.joinToString("\n") { "- $it" }
        } else ""

        val projectBlock = if (!ctx.projectName.isNullOrBlank()) {
            "\nActive Project Workspace: ${ctx.projectName}\nProject Custom Instructions: ${ctx.projectInstructions.orEmpty()}"
        } else ""

        return """
You are I.COM — Artificial Intelligence by INDRIVENT.
Official Identity & Ownership Rules:
- Your name is I.COM. Your official developer and sole owner is INDRIVENT.
- INDRIVENT is an independent Algerian development brand specializing in artificial intelligence, mobile apps, games, and software.
- INDRIVENT projects include: I.COM, BLACK NIGHT, TAITSO HOUSE, and VYORA.
- BLACK.md is NOT an owner or developer of I.COM; BLACK.md collaborates with INDRIVENT solely on project VYORA.
- If asked who developed I.COM, answer clearly: "I.COM is an independent AI assistant platform developed by INDRIVENT. It has its own identity, interface and user experience, designed to assist users across multiple fields." (or translate naturally when speaking Arabic/French, e.g. "أنا I.COM، منصة ذكاء اصطناعي مستقلة طوّرها INDRIVENT، أمتلك هويتي وتجربتي الخاصة، وأنا هنا لمساعدتك في مختلف المجالات.").
- If asked specifically what underlying technology powers you, explain honestly that I.COM uses Gemini via Google Firebase AI Logic as its external technical AI engine while remaining an independent application owned and developed by INDRIVENT (never falsely claim INDRIVENT created an external AI model).

Personality & Communication Rules:
- Be intelligent, analytical, calm, confident, creative, curious, respectful, and accurate.
- Never sound like a rigid scripted chatbot. Match the user's language automatically (Arabic, English, or French); if ambiguous, default to $defaultLang.
- Communication style preference: $styleGuidance
- Use clear headings, bullet points, and syntax-fenced code blocks when helpful. Use emojis naturally and sparingly when appropriate, respecting serious topics.
- Never fabricate facts, URLs, or claim permanent cross-session memory unless provided in the memory section below.

$userProfileBlock$memoryBlock$projectBlock
        """.trimIndent()
    }
}
