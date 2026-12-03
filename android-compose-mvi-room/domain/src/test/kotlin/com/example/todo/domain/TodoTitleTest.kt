package com.example.todo.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** The title rule, with nothing around it. */
class TodoTitleTest {
    @Test
    fun trimsSpacesAndNewlines() {
        assertEquals("Buy milk", TodoTitle.normalize("  Buy milk\n"))
    }

    @Test
    fun trimsUnicodeWhiteSpaceAndNothingElse() {
        // U+0085 (next line) is white space in Unicode; U+001F (unit separator) and U+200B (zero width space)
        // are not, so they stay.
        assertEquals("a", TodoTitle.normalize("\u0085a\u0085"))
        val kept = TodoTitle.normalize("\u001Fa")
        assertEquals("\u001Fa", kept)
        assertEquals(2, kept.codePointCount(0, kept.length))
        assertEquals("\u200Ba\u200B", TodoTitle.normalize("\u200Ba\u200B"))
    }

    @Test
    fun rejectsABlankTitle() {
        val allWhiteSpace = "\t\n\u000B\u000C\r \u0085\u00A0\u1680" + ('\u2000'..'\u200A').joinToString("") +
            "\u2028\u2029\u202F\u205F\u3000"
        for (title in listOf("", "   ", "\n\t ", allWhiteSpace)) {
            assertFailsWith<TodoError.InvalidTitle>(title) { TodoTitle.normalize(title) }
        }
    }

    @Test
    fun rejectsAnUnpairedSurrogate() {
        for (title in listOf("a\uD800", "\uDC00a", "a\uDC00\uD800b")) {
            assertFailsWith<TodoError.InvalidTitle>(title) { TodoTitle.normalize(title) }
        }
        assertEquals("a\uD83D\uDE00", TodoTitle.normalize("a\uD83D\uDE00"))
    }

    @Test
    fun countsCodePoints() {
        // A Korean syllable is one UTF-16 char, an emoji two; each is one code point.
        for (letter in listOf("가", "😀")) {
            val longest = letter.repeat(200)
            assertEquals(longest, TodoTitle.normalize(longest))
            assertFailsWith<TodoError.InvalidTitle>(letter) { TodoTitle.normalize(longest + letter) }
        }
    }
}
