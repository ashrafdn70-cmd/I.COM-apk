package com.example

import com.example.core.OfficialAssetRegistry
import com.example.core.PasswordHasher
import com.example.data.ai.WebSearchService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun recoveryCode_hasExpectedFormat() {
        val code = PasswordHasher.generateRecoveryCode()
        assertTrue(code.startsWith("IND-"))
        assertEquals(23, code.length) // IND-XXXX-XXXX-XXXX-XXXX
    }

    @Test
    fun indriventId_isSanitizedAndUniquePrefix() {
        val id = PasswordHasher.generateUniqueIndriventId("أحمد Dev!")
        assertTrue(id.contains("_"))
        val emptyFallback = PasswordHasher.generateUniqueIndriventId("!!!")
        assertTrue(emptyFallback.startsWith("user_"))
    }

    @Test
    fun passwordStrength_scoresIncreaseWithComplexity() {
        assertEquals(0, PasswordHasher.evaluatePasswordStrength("abc"))
        assertTrue(PasswordHasher.evaluatePasswordStrength("Strong#Pass2026") >= 4)
    }

    @Test
    fun officialAssetRegistry_detectsIndriventAndIcomWithoutMixing() {
        val indriventOnly = OfficialAssetRegistry.detectReferenceAssets(
            text = "من هو INDRIVENT؟",
            blackMdUri = null,
            vyoraUri = null
        )
        assertTrue(indriventOnly.all { it.brand == "INDRIVENT" })
        assertFalse(indriventOnly.any { it.brand == "BLACK.md" })

        val blackMdMissingUri = OfficialAssetRegistry.detectReferenceAssets(
            text = "What is BLACK.md?",
            blackMdUri = null,
            vyoraUri = null
        )
        assertTrue(blackMdMissingUri.isEmpty())

        val blackMdWithUri = OfficialAssetRegistry.detectReferenceAssets(
            text = "Tell me about BLACK.md",
            blackMdUri = "content://example/black.png",
            vyoraUri = null
        )
        assertEquals(1, blackMdWithUri.size)
        assertEquals("BLACK.md", blackMdWithUri.first().brand)
    }

    @Test
    fun passwordStrength_detectsWeakAndStrong() {
        assertEquals(0, PasswordHasher.evaluatePasswordStrength("123"))
        assertEquals(4, PasswordHasher.evaluatePasswordStrength("Indrivent#2027!"))
    }

    @Test
    fun webSearchService_imageTriggersExcludeOfficialBrands() {
        assertTrue(WebSearchService.shouldSearchImagesForPrompt("Who is Google?"))
        assertTrue(WebSearchService.shouldSearchImagesForPrompt("من هو سوكو؟"))
        assertFalse(WebSearchService.shouldSearchImagesForPrompt("Who developed I.COM?"))
        assertFalse(WebSearchService.shouldSearchImagesForPrompt("Tell me about INDRIVENT"))
        assertFalse(WebSearchService.shouldSearchImagesForPrompt("What is VYORA by BLACK.md?"))
        assertTrue(WebSearchService.decodeImagesJson("").isEmpty())
    }
}
