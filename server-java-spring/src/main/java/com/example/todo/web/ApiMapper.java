package com.example.todo.web;

import com.example.todo.domain.Changes;
import com.example.todo.domain.TodoChange;
import com.example.todo.web.ApiModels.ChangesBody;
import com.example.todo.web.ApiModels.TodoBody;
import java.nio.charset.StandardCharsets;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns request bodies into domain objects and domain objects into response bodies, so the domain never sees a JSON
 * field name and the API never sees a domain type.
 *
 * <p>A push is read from the JSON tree by hand, as strictly as the other servers read it: no missing or extra fields,
 * and no "true" or 1 for true. Jackson's data binding would take "true" and 1 as true and 5 as "5", and skip extra
 * fields.
 */
final class ApiMapper {

    static final int MAX_CHANGES = 500;

    private static final List<String> TODO_FIELDS = List.of("id", "title", "isDone", "updatedAt", "deleted");

    private static final Pattern UUID_TEXT =
            Pattern.compile("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");

    // An RFC 3339 date-time with a time zone, such as 2026-12-03T10:15:30.123Z or 2026-12-03T19:15:30.123+09:00.
    private static final Pattern DATE_TIME = Pattern.compile(
            "([0-9]{4})-([0-9]{2})-([0-9]{2})[Tt]([0-9]{2}):([0-9]{2}):([0-9]{2})"
                    + "(?:\\.([0-9]+))?(?:Z|([+-])([0-9]{2}):([0-9]{2}))");

    private static final Pattern DIGITS = Pattern.compile("[0-9]+");

    // UTC with milliseconds and a Z: 2026-12-03T10:15:30.123Z.
    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm:ss.SSS'Z'").withZone(ZoneOffset.UTC);

    private ApiMapper() {
    }

    /** The changes of a push body (Push in openapi.yaml), or InvalidRequest for the first thing wrong with it. */
    static List<TodoChange> toDomain(Map<String, Object> body) {
        onlyFields(body, List.of("changes"), "body");
        if (!(body.get("changes") instanceof List<?> items)) {
            throw new InvalidRequest("body.changes", "Input should be a list");
        }
        if (items.isEmpty() || items.size() > MAX_CHANGES) {
            throw new InvalidRequest("body.changes", "Input should have 1 to " + MAX_CHANGES + " to-dos, not " + items.size());
        }
        var changes = new ArrayList<TodoChange>(items.size());
        for (int index = 0; index < items.size(); index++) {
            changes.add(toDomain(items.get(index), "body.changes." + index));
        }
        return changes;
    }

    private static TodoChange toDomain(Object item, String where) {
        if (!(item instanceof Map<?, ?> fields)) {
            throw new InvalidRequest(where, "Input should be an object");
        }
        onlyFields(fields, TODO_FIELDS, where);
        return new TodoChange(
                id(fields.get("id"), where + ".id"),
                text(fields.get("title"), where + ".title"),
                bool(fields.get("isDone"), where + ".isDone"),
                time(fields.get("updatedAt"), where + ".updatedAt"),
                bool(fields.get("deleted"), where + ".deleted"));
    }

    static ChangesBody toApi(Changes changes) {
        return new ChangesBody(
                changes.todos().stream()
                        .map(todo -> new TodoBody(todo.id().toString(), todo.title(), todo.isDone(),
                                TIME.format(todo.updatedAt()), todo.deleted(), todo.revision()))
                        .toList(),
                changes.latestRevision());
    }

    /** {@code since}: absent means 0; otherwise decimal digits, at most the largest revision SQLite can hold. */
    static long since(String value) {
        if (value == null) {
            return 0;
        }
        try {
            if (DIGITS.matcher(value).matches()) {
                return Long.parseLong(value);
            }
        } catch (NumberFormatException tooLarge) {
            // Falls through to the answer for any other bad value.
        }
        throw new InvalidRequest("query.since", "Input should be an integer, 0 or greater");
    }

    /**
     * {@code updatedAt}, if it is an RFC 3339 date-time with a time zone in the years 1–9999. Digits after the
     * milliseconds are dropped, as the API keeps milliseconds. A leap second (:60) is refused.
     */
    static Optional<Instant> parseTime(String text) {
        Matcher match = DATE_TIME.matcher(text);
        if (!match.matches()) {
            return Optional.empty();
        }
        int year = Integer.parseInt(match.group(1));
        String fraction = match.group(7) == null ? "" : match.group(7);
        int millis = Integer.parseInt((fraction + "000").substring(0, 3));
        int offsetHours = match.group(9) == null ? 0 : Integer.parseInt(match.group(9));
        int offsetMinutes = match.group(10) == null ? 0 : Integer.parseInt(match.group(10));
        if (year < 1 || offsetHours > 23 || offsetMinutes > 59) {
            return Optional.empty();
        }
        try {
            // LocalDateTime.of refuses a date or time that does not exist: February 30, 24:00, 23:59:60.
            LocalDateTime local = LocalDateTime.of(year, Integer.parseInt(match.group(2)), Integer.parseInt(match.group(3)),
                    Integer.parseInt(match.group(4)), Integer.parseInt(match.group(5)), Integer.parseInt(match.group(6)),
                    millis * 1_000_000);
            long offsetSeconds = ("-".equals(match.group(8)) ? -1 : 1) * (offsetHours * 3_600L + offsetMinutes * 60L);
            Instant time = local.toInstant(ZoneOffset.UTC).minusSeconds(offsetSeconds);
            int utcYear = time.atOffset(ZoneOffset.UTC).getYear();
            return utcYear >= 1 && utcYear <= 9999 ? Optional.of(time) : Optional.empty();
        } catch (DateTimeException doesNotExist) {
            return Optional.empty();
        }
    }

    /** Every field in {@code names} is there, and no other. */
    private static void onlyFields(Map<?, ?> fields, List<String> names, String where) {
        for (Object key : fields.keySet()) {
            if (!names.contains(key)) {
                throw new InvalidRequest(where + "." + key, "Extra inputs are not permitted");
            }
        }
        for (String name : names) {
            if (!fields.containsKey(name)) {
                throw new InvalidRequest(where + "." + name, "Field required");
            }
        }
    }

    private static UUID id(Object value, String where) {
        // Any case is accepted, as RFC 9562 allows; UUID.toString() gives the lowercase form the server keeps.
        if (value instanceof String text && UUID_TEXT.matcher(text).matches()) {
            return UUID.fromString(text);
        }
        throw new InvalidRequest(where, "Input should be a valid UUID");
    }

    private static String text(Object value, String where) {
        if (!(value instanceof String text)) {
            throw new InvalidRequest(where, "Input should be a string");
        }
        // An unpaired UTF-16 surrogate, which JSON can carry as an escape, is no character at all, and SQLite
        // would store it as "?".
        if (!StandardCharsets.UTF_8.newEncoder().canEncode(text)) {
            throw new InvalidRequest(where, "Input should be valid Unicode text");
        }
        return text;
    }

    private static boolean bool(Object value, String where) {
        if (value instanceof Boolean flag) {
            return flag;
        }
        throw new InvalidRequest(where, "Input should be true or false");
    }

    private static Instant time(Object value, String where) {
        if (value instanceof String text) {
            Optional<Instant> time = parseTime(text);
            if (time.isPresent()) {
                return time.get();
            }
        }
        throw new InvalidRequest(where, "Input should be a date-time with a time zone, such as Z");
    }
}
