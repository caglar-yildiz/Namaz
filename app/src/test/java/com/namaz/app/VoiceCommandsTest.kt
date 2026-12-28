package com.namaz.app

import org.junit.Assert.assertEquals
import org.junit.Test

class VoiceCommandsTest {
    @Test fun understandsDocumentedPhrases() {
        val expected = mapOf(
            "Namaza ne kadar kaldı" to VoiceCommand.NextPrayer,
            "Öğle ne zaman" to VoiceCommand.PrayerTime("Öğle"),
            "İkindi ne zaman" to VoiceCommand.PrayerTime("İkindi"),
            "Akşam namazını kıldım" to VoiceCommand.MarkPrayed,
            "Tespih" to VoiceCommand.OpenDhikr,
            "Dua" to VoiceCommand.OpenDuas,
            "Vakitleri oku" to VoiceCommand.OpenTimes,
            "Bugün günlerden ne" to VoiceCommand.Today,
            "Yardım" to VoiceCommand.Help,
            "" to VoiceCommand.Unknown
        )
        expected.forEach { (phrase, command) -> assertEquals(phrase, command, VoiceCommands.parse(phrase)) }
    }

    @Test fun usesFirstUnderstoodAlternative() =
        assertEquals(VoiceCommand.OpenDhikr, VoiceCommands.parse(listOf("tes pi", "tespih")))
}
