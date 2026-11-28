package com.happypuppy.simplerandomreminders.util

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EmojiUtilsTest {

    @Test
    fun `empty string is accepted as valid single-or-empty grapheme`() {
        assertTrue(isSingleGrapheme(""))
    }

    @Test
    fun `basic emojis and single characters are accepted`() {
        assertTrue(isSingleGrapheme("\uD83D\uDCA7")) // 💧
        assertTrue(isSingleGrapheme("\uD83D\uDE80")) // 🚀
        assertTrue(isSingleGrapheme("\u2728")) // ✨
        assertTrue(isSingleGrapheme("A"))
    }

    @Test
    fun `variation selector, flag, skin tone, and ZWJ emojis count as one grapheme`() {
        assertTrue(isSingleGrapheme("\u2764\uFE0F")) // ❤️
        assertTrue(isSingleGrapheme("\u2600\uFE0F")) // ☀️
        assertTrue(isSingleGrapheme("\uD83C\uDFDB\uFE0F")) // 🏛️
        assertTrue(isSingleGrapheme("\uD83C\uDDFA\uD83C\uDDF8")) // 🇺🇸
        assertTrue(isSingleGrapheme("\uD83D\uDC4D\uD83C\uDFFD")) // 👍🏽
        assertTrue(isSingleGrapheme("\uD83D\uDC69\u200D\uD83D\uDCBB")) // 👩‍💻
    }

    @Test
    fun `multiple emojis or multi-character strings are rejected`() {
        assertFalse(isSingleGrapheme("\uD83D\uDCA7\uD83D\uDCAA")) // 💧💪
        assertFalse(isSingleGrapheme("AB"))
        assertFalse(isSingleGrapheme("\uD83D\uDCA7 "))
    }
}
