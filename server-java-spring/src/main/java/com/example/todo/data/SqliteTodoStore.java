package com.example.todo.data;

import com.example.todo.domain.Changes;
import com.example.todo.domain.Todo;
import com.example.todo.domain.TodoChange;
import com.example.todo.domain.TodoStore;
import java.nio.file.Path;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.JdbcTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.sqlite.SQLiteConfig;
import org.sqlite.SQLiteDataSource;

/**
 * {@code TodoStore} on one SQLite file, through JDBC.
 *
 * <p>Every call opens its own connection, so the server's threads can use the store at once. sqlite-jdbc begins every
 * transaction IMMEDIATE: a write takes SQLite's write lock before it reads the latest revision, so two requests can
 * never give out the same revision. A read runs in one transaction too, so the to-dos and the latest revision match;
 * it takes the same lock, which costs little for transactions this short.
 */
public final class SqliteTodoStore implements TodoStore {

    private static final String SCHEMA = """
            CREATE TABLE IF NOT EXISTS todos (
                id         TEXT PRIMARY KEY,
                title      TEXT    NOT NULL,
                is_done    INTEGER NOT NULL,
                updated_at TEXT    NOT NULL,
                deleted    INTEGER NOT NULL,
                revision   INTEGER NOT NULL UNIQUE
            )""";

    private static final String UPSERT = """
            INSERT INTO todos (id, title, is_done, updated_at, deleted, revision)
            VALUES (?, ?, ?, ?, ?, ?)
            ON CONFLICT (id) DO UPDATE SET
                title = excluded.title, is_done = excluded.is_done, updated_at = excluded.updated_at,
                deleted = excluded.deleted, revision = excluded.revision""";

    // updatedAt is stored as the API writes it: UTC with milliseconds and a Z, 2026-12-03T10:15:30.123Z.
    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm:ss.SSS'Z'").withZone(ZoneOffset.UTC);

    private final JdbcClient jdbc;
    private final TransactionTemplate transactions;

    public SqliteTodoStore(Path database) {
        var config = new SQLiteConfig();
        config.setTransactionMode(SQLiteConfig.TransactionMode.IMMEDIATE);
        config.setBusyTimeout(10_000);
        var dataSource = new SQLiteDataSource(config);
        dataSource.setUrl("jdbc:sqlite:" + database);

        this.jdbc = JdbcClient.create(dataSource);
        this.transactions = new TransactionTemplate(new JdbcTransactionManager(dataSource));
        jdbc.sql(SCHEMA).update();
    }

    @Override
    public Changes apply(List<TodoChange> changes) {
        return inTransaction(() -> {
            long revision = latestRevision();
            var stored = new ArrayList<Todo>(changes.size());
            for (TodoChange change : changes) {
                revision += 1;
                Todo todo = Todo.of(change, revision);
                jdbc.sql(UPSERT)
                        .params(todo.id().toString(), todo.title(), todo.isDone() ? 1 : 0,
                                TIME.format(todo.updatedAt()), todo.deleted() ? 1 : 0, todo.revision())
                        .update();
                stored.add(todo);
            }
            return new Changes(stored, revision);
        });
    }

    @Override
    public Changes changesSince(long revision) {
        return inTransaction(() -> new Changes(
                jdbc.sql("SELECT * FROM todos WHERE revision > ? ORDER BY revision")
                        .param(revision)
                        .query(SqliteTodoStore::toTodo)
                        .list(),
                latestRevision()));
    }

    private long latestRevision() {
        return jdbc.sql("SELECT COALESCE(MAX(revision), 0) FROM todos").query(Long.class).single();
    }

    private Changes inTransaction(Supplier<Changes> work) {
        return Objects.requireNonNull(transactions.execute(status -> work.get()));
    }

    private static Todo toTodo(ResultSet row, int number) throws SQLException {
        return new Todo(
                UUID.fromString(row.getString("id")),
                row.getString("title"),
                row.getInt("is_done") != 0,
                Instant.parse(row.getString("updated_at")),
                row.getInt("deleted") != 0,
                row.getLong("revision"));
    }
}
