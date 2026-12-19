package com.sevengod007.bambarakuma

internal const val BAMBARA_LANGUAGE = "bam_Latn"
internal val PARTNER_LANGUAGES = listOf("fra_Latn", "eng_Latn")

/** A fixed input side, not a mutable translation direction. */
internal enum class ConversationSide { Partner, Bambara }

internal data class TranslationDirection(val source: String, val target: String)

/** Both keyboard and microphone input use the same language pair. */
internal fun conversationDirection(
    side: ConversationSide,
    partnerLanguage: String
): TranslationDirection {
    require(partnerLanguage in PARTNER_LANGUAGES) { "Unsupported conversation language" }
    return when (side) {
        ConversationSide.Partner -> TranslationDirection(partnerLanguage, BAMBARA_LANGUAGE)
        ConversationSide.Bambara -> TranslationDirection(BAMBARA_LANGUAGE, partnerLanguage)
    }
}

/** Djelia currently generates Bambara speech; English and French use Android TTS. */
internal fun canReadAloud(language: String): Boolean =
    language == BAMBARA_LANGUAGE || language == "fra_Latn" || language == "eng_Latn"

internal fun usesSystemTextToSpeech(language: String): Boolean =
    language == "fra_Latn" || language == "eng_Latn"
