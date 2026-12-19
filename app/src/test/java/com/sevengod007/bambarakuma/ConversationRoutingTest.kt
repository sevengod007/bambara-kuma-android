package com.sevengod007.bambarakuma

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pure routing tests: no device, microphone, network, or paid API. */
class ConversationRoutingTest {
    @Test fun frenchInputTargetsBambara() {
        assertEquals(TranslationDirection("fra_Latn", "bam_Latn"),
            conversationDirection(ConversationSide.Partner, "fra_Latn"))
    }

    @Test fun englishInputTargetsBambara() {
        assertEquals(TranslationDirection("eng_Latn", "bam_Latn"),
            conversationDirection(ConversationSide.Partner, "eng_Latn"))
    }

    @Test fun bambaraInputTargetsSelectedFrench() {
        assertEquals(TranslationDirection("bam_Latn", "fra_Latn"),
            conversationDirection(ConversationSide.Bambara, "fra_Latn"))
    }

    @Test fun bambaraInputTargetsSelectedEnglish() {
        assertEquals(TranslationDirection("bam_Latn", "eng_Latn"),
            conversationDirection(ConversationSide.Bambara, "eng_Latn"))
    }

    @Test fun changingPartnerLanguageDoesNotMutateAnInFlightDirection() {
        val started = conversationDirection(ConversationSide.Bambara, "fra_Latn")
        val next = conversationDirection(ConversationSide.Bambara, "eng_Latn")
        assertEquals("fra_Latn", started.target)
        assertEquals("eng_Latn", next.target)
    }

    @Test(expected = IllegalArgumentException::class)
    fun cannotSelectBambaraAsThePartnerLanguage() {
        conversationDirection(ConversationSide.Partner, "bam_Latn")
    }

    @Test fun partnerDropdownOnlyOffersFrenchAndEnglish() {
        assertEquals(listOf("fra_Latn", "eng_Latn"), PARTNER_LANGUAGES)
    }

    @Test fun readAloudIsAvailableForBambaraFrenchAndEnglish() {
        assertTrue(canReadAloud("bam_Latn"))
        assertTrue(canReadAloud("fra_Latn"))
        assertTrue(canReadAloud("eng_Latn"))
        assertFalse(canReadAloud("unknown"))
        assertFalse(usesSystemTextToSpeech("bam_Latn"))
        assertTrue(usesSystemTextToSpeech("fra_Latn"))
        assertTrue(usesSystemTextToSpeech("eng_Latn"))
        assertFalse(usesSystemTextToSpeech("unknown"))
    }
}
