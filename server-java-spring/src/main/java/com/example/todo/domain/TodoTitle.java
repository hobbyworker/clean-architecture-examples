package com.example.todo.domain;

import java.util.regex.Pattern;

/** The title rule: leading and trailing whitespace (newlines too) removed, then 1–200 Unicode code points. */
public final class TodoTitle {

    public static final int MAX_LENGTH = 200;

    // The whitespace of the title rule: the 25 characters with the Unicode White_Space property.
    // String.strip() would keep U+0085, U+00A0, U+2007 and U+202F, and remove U+001C–U+001F.
    private static final Pattern SPACE = Pattern.compile("\\p{IsWhite_Space}");

    private TodoTitle() {
    }

    /** The title as the server keeps it, or InvalidTitle. */
    public static String normalize(String title) {
        int start = 0;
        int end = title.length();
        while (start < end && isSpace(title.charAt(start))) {
            start += 1;
        }
        while (end > start && isSpace(title.charAt(end - 1))) {
            end -= 1;
        }
        String trimmed = title.substring(start, end);

        if (trimmed.isEmpty()) {
            throw new InvalidTitle("The title is empty.");
        }
        // length() counts UTF-16 units, so one emoji would count as two; codePointCount counts characters.
        if (trimmed.codePointCount(0, trimmed.length()) > MAX_LENGTH) {
            throw new InvalidTitle("The title is longer than " + MAX_LENGTH + " characters.");
        }
        return trimmed;
    }

    private static boolean isSpace(char unit) {
        return SPACE.matcher(String.valueOf(unit)).matches();
    }
}
