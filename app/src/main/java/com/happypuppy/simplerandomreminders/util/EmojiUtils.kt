package com.happypuppy.simplerandomreminders.util

import java.text.BreakIterator
import java.util.Locale

/**
 * Returns true if [text] is empty or contains exactly one user-perceived grapheme cluster
 * (supporting variation-selector emojis like ❤️/☀️, flags, skin-tone modifiers, and ZWJ sequences).
 */
fun isSingleGrapheme(text: String): Boolean {
    if (text.isEmpty()) return true
    val iterator = BreakIterator.getCharacterInstance(Locale.ROOT)
    iterator.setText(text)
    val firstEnd = iterator.next()
    return firstEnd != BreakIterator.DONE && iterator.next() == BreakIterator.DONE
}
