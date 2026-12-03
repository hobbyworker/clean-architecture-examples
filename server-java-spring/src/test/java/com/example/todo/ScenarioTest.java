package com.example.todo;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.Banner;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import tools.jackson.databind.json.JsonMapper;

/** The server scenarios of spec/scenarios.md (S1–S11), through the HTTP routes, on a fresh database each time. */
class ScenarioTest {

    private static final JsonMapper json = JsonMapper.builder().build();
    private static final HttpClient http = HttpClient.newHttpClient();

    @TempDir
    Path folder;

    private Server server;

    /** The app of the composition root on {@code database}, listening on a free port. */
    record Server(ConfigurableApplicationContext context, URI base) implements AutoCloseable {

        static Server start(Path database) {
            var context = new SpringApplicationBuilder(AppContainer.class)
                    .bannerMode(Banner.Mode.OFF)
                    .logStartupInfo(false)
                    .run("--server.port=0", "--todo.database=" + database, "--logging.level.root=warn");
            String port = context.getEnvironment().getRequiredProperty("local.server.port");
            return new Server(context, URI.create("http://127.0.0.1:" + port));
        }

        @Override
        public void close() {
            context.close();
        }
    }

    @BeforeEach
    void start() {
        server = Server.start(folder.resolve("todo.db"));
    }

    @AfterEach
    void stop() {
        server.close();
    }

    static Map<String, Object> change(String title) {
        return change(title, UUID.randomUUID().toString(), false);
    }

    static Map<String, Object> change(String title, String id, boolean deleted) {
        var change = new HashMap<String, Object>();
        change.put("id", id);
        change.put("title", title);
        change.put("isDone", false);
        change.put("updatedAt", "2026-12-03T10:15:30.123Z");
        change.put("deleted", deleted);
        return change;
    }

    static Map<String, Object> with(Map<String, Object> change, String key, Object value) {
        var copy = new HashMap<>(change);
        copy.put(key, value);
        return copy;
    }

    HttpResponse<String> post(String path, Object body) throws Exception {
        var request = HttpRequest.newBuilder(server.base().resolve(path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)))
                .build();
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }

    HttpResponse<String> get(String path) throws Exception {
        return get(server, path);
    }

    static HttpResponse<String> get(Server server, String path) throws Exception {
        return http.send(HttpRequest.newBuilder(server.base().resolve(path)).build(), HttpResponse.BodyHandlers.ofString());
    }

    @SafeVarargs
    final HttpResponse<String> push(Map<String, Object>... changes) throws Exception {
        return post("/todos/changes", Map.of("changes", List.of(changes)));
    }

    Map<String, Object> stored(long since) throws Exception {
        return stored(server, since);
    }

    static Map<String, Object> stored(Server server, long since) throws Exception {
        HttpResponse<String> response = get(server, "/todos/changes?since=" + since);
        assertThat(response.statusCode()).isEqualTo(200);
        return body(response);
    }

    @SuppressWarnings("unchecked")
    static Map<String, Object> body(HttpResponse<String> response) {
        return json.readValue(response.body(), Map.class);
    }

    @SuppressWarnings("unchecked")
    static List<Map<String, Object>> todos(Map<String, Object> body) {
        return (List<Map<String, Object>>) body.get("changes");
    }

    @SuppressWarnings("unchecked")
    static Object errorCode(HttpResponse<String> response) {
        return ((Map<String, Object>) body(response).get("error")).get("code");
    }

    static final Map<String, Object> EMPTY = Map.of("changes", List.of(), "latestRevision", 0);

    @Test
    void s1EmptyServer() throws Exception {
        assertThat(stored(0)).isEqualTo(EMPTY);
    }

    @Test
    void s2PushOne() throws Exception {
        Map<String, Object> sent = change("Buy milk");
        HttpResponse<String> response = push(sent);
        assertThat(response.statusCode()).isEqualTo(200);
        var expected = Map.of("changes", List.of(with(sent, "revision", 1)), "latestRevision", 1);
        assertThat(body(response)).isEqualTo(expected);
        assertThat(stored(0)).isEqualTo(expected);
    }

    @Test
    void s3TitleIsTrimmed() throws Exception {
        assertThat(todos(body(push(change("  Buy milk  ")))).getFirst().get("title")).isEqualTo("Buy milk");
        assertThat(todos(stored(0)).getFirst().get("title")).isEqualTo("Buy milk");
    }

    @Test
    void s4OneBlankTitleRejectsTheRequest() throws Exception {
        HttpResponse<String> response = push(change("Buy milk"), change("   "));
        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(errorCode(response)).isEqualTo("invalid_title");
        assertThat(stored(0)).isEqualTo(EMPTY);
    }

    @ParameterizedTest
    @ValueSource(strings = {"가", "😀"})
    void s5TitleLengthCountsCodePoints(String letter) throws Exception {
        assertThat(push(change(letter.repeat(200))).statusCode()).isEqualTo(200);
        HttpResponse<String> response = push(change(letter.repeat(201)));
        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(errorCode(response)).isEqualTo("invalid_title");
    }

    @Test
    void s6TheChangeReceivedLastWins() throws Exception {
        String id = UUID.randomUUID().toString();
        push(change("First", id, false));
        push(change("Second", id, false));
        assertThat(todos(stored(0))).extracting(todo -> List.of(todo.get("title"), todo.get("revision")))
                .containsExactly(List.of("Second", 2));
    }

    @Test
    void s7SinceReturnsOnlyLaterChanges() throws Exception {
        for (String title : List.of("One", "Two", "Three")) {
            push(change(title));
        }
        Map<String, Object> body = stored(2);
        assertThat(todos(body)).extracting(todo -> List.of(todo.get("title"), todo.get("revision")))
                .containsExactly(List.of("Three", 3));
        assertThat(body.get("latestRevision")).isEqualTo(3);
    }

    @Test
    void s8ADeletionIsKept() throws Exception {
        push(change("Buy milk", UUID.randomUUID().toString(), true));
        assertThat(todos(stored(0)).getFirst().get("deleted")).isEqualTo(true);
    }

    static Stream<Arguments> invalidRequests() {
        var withoutTitle = change("Buy milk");
        withoutTitle.remove("title");
        return Stream.of(
                Arguments.of("missing field", Map.of("changes", List.of(withoutTitle))),
                Arguments.of("extra field", Map.of("changes", List.of(with(change("Buy milk"), "color", "red")))),
                Arguments.of("bad id", Map.of("changes", List.of(change("Buy milk", "not-a-uuid", false)))),
                Arguments.of("isDone not boolean", Map.of("changes", List.of(with(change("Buy milk"), "isDone", "yes")))),
                Arguments.of("time without zone",
                        Map.of("changes", List.of(with(change("Buy milk"), "updatedAt", "2026-12-03T10:15:30")))),
                Arguments.of("empty", Map.of("changes", List.of())),
                Arguments.of("extra key", Map.of("changes", List.of(change("Buy milk")), "extra", true)),
                Arguments.of("id in braces",
                        Map.of("changes", List.of(change("Buy milk", "{0b7e3c1e-5d4a-4f6b-9a1c-2e3f4a5b6c7d}", false)))),
                Arguments.of("space for T",
                        Map.of("changes", List.of(with(change("Buy milk"), "updatedAt", "2026-12-03 10:15:30.123Z")))),
                Arguments.of("before year 1 in UTC",
                        Map.of("changes", List.of(with(change("Buy milk"), "updatedAt", "0001-01-01T00:00:00+01:00")))));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidRequests")
    void s9InvalidRequests(String name, Map<String, Object> body) throws Exception {
        HttpResponse<String> response = post("/todos/changes", body);
        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(errorCode(response)).isEqualTo("invalid_request");
        assertThat(stored(0)).isEqualTo(EMPTY);
    }

    @Test
    void s9AnUnpairedSurrogateInATitle() throws Exception {
        // The JSON escape for U+D800 alone, as an app could send it. It is written out: a Java string holding the
        // character itself would reach the server as "?".
        String body = json.writeValueAsString(Map.of("changes", List.of(change("Tea")))).replace("Tea", "Tea\\ud800");
        var request = HttpRequest.newBuilder(server.base().resolve("/todos/changes"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(errorCode(response)).isEqualTo("invalid_request");
        assertThat(stored(0)).isEqualTo(EMPTY);
    }

    @ParameterizedTest
    @ValueSource(strings = {"since=-1", "since=abc", "since=9223372036854775808", "since=1&since=2"})
    void s10BadSince(String query) throws Exception {
        HttpResponse<String> response = get("/todos/changes?" + query);
        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(errorCode(response)).isEqualTo("invalid_request");
    }

    @Test
    void s11Health() throws Exception {
        HttpResponse<String> response = get("/health");
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(body(response)).isEqualTo(Map.of("status", "ok"));
    }

    @Test
    void updatedAtComesBackInUtc() throws Exception {
        var sent = with(change("Buy milk"), "updatedAt", "2026-12-03T19:15:30.123+09:00");
        assertThat(todos(body(push(sent))).getFirst().get("updatedAt")).isEqualTo("2026-12-03T10:15:30.123Z");
    }

    @Test
    void theListSurvivesARestart() throws Exception {
        push(change("Kept"));
        try (var restarted = Server.start(folder.resolve("todo.db"))) {
            assertThat(todos(stored(restarted, 0))).extracting(todo -> todo.get("title")).containsExactly("Kept");
        }
    }
}
