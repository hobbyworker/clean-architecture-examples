package com.example.todo.domain

/** The title rule: leading and trailing white space (newlines too) removed, then 1–200 Unicode code points. */
object TodoTitle {
    const val MAX_LENGTH = 200

    fun normalize(title: String): String {
        val trimmed = title.trim { it in whiteSpace }
        // Count code points, not UTF-16 chars, so an emoji counts as one, the same as in every other sample.
        if (trimmed.isEmpty() || trimmed.codePointCount(0, trimmed.length) > MAX_LENGTH) throw TodoError.InvalidTitle()
        // A Kotlin string can hold half of a surrogate pair, which is no character. The server refuses such a title,
        // and one to-do it refuses would hold back every later push, so it never gets saved.
        if (hasUnpairedSurrogate(trimmed)) throw TodoError.InvalidTitle()
        return trimmed
    }

    private fun hasUnpairedSurrogate(text: String): Boolean {
        var index = 0
        while (index < text.length) {
            val char = text[index]
            index += when {
                char.isHighSurrogate() && index + 1 < text.length && text[index + 1].isLowSurrogate() -> 2
                char.isSurrogate() -> return true
                else -> 1
            }
        }
        return false
    }

    /**
     * The 25 characters of Unicode's White_Space property, which every sample trims. Kotlin's own trim() differs:
     * it also removes U+001C–U+001F and keeps U+0085.
     */
    private val whiteSpace: Set<Char> =
        (('\u0009'..'\u000D') + '\u0020' + '\u0085' + '\u00A0' + '\u1680' + ('\u2000'..'\u200A') +
            '\u2028' + '\u2029' + '\u202F' + '\u205F' + '\u3000').toSet()
}
