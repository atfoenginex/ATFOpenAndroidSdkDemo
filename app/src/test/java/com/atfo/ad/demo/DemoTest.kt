package com.atfo.ad.demo

import com.atfo.ad.demo.feed.templateSize
import com.atfo.ad.demo.view.redact
import org.junit.Assert.assertEquals
import org.junit.Test

class DemoTest {
    @Test
    fun templateHeightStaysAt200DpAcrossScreenWidths() {
        assertEquals(328 to 200, templateSize(360, 1f))
        assertEquals(448 to 200, templateSize(480, 1f))
    }

    @Test
    fun templateConvertsBothDimensionsToPixelsAfterApplyingMargins() {
        assertEquals(985 to 600, templateSize(1080, 3f))
        assertEquals(997 to 525, templateSize(1080, 2.625f))
    }

    @Test
    fun logRedactsEveryOccurrenceIncludingLiteralSpecialCharacters() {
        val value = "a.*b"
        assertEquals("code=2 [已隐藏]/[已隐藏]", redact("code=2 $value/$value", value))
    }

    @Test
    fun missingSecretKeepsTheSetupHintReadable() {
        val hint = "缺少密钥，见 README"
        assertEquals(hint, redact(hint, ""))
    }
}
