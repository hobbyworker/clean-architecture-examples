package com.example.todo;

import com.example.todo.data.SqliteTodoStore;
import com.example.todo.domain.AcceptChanges;
import com.example.todo.domain.GetChanges;
import com.example.todo.domain.TodoStore;
import com.example.todo.web.ApiErrors;
import com.example.todo.web.JsonOnly;
import com.example.todo.web.TodoController;
import java.nio.file.Path;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.Bean;

/**
 * The composition root ({@code AppContainer}): the only class that knows the concrete classes and wires them.
 *
 * <p>Spring creates the objects, but only from the methods below. There is no component scan, so the domain and the
 * data layer carry no Spring annotation, and nothing gets wired that is not written here.
 */
@SpringBootConfiguration
@EnableAutoConfiguration
public class AppContainer {

    @Bean
    TodoStore todoStore(@Value("${todo.database}") String database) {
        return new SqliteTodoStore(Path.of(database));
    }

    @Bean
    AcceptChanges acceptChanges(TodoStore store) {
        return new AcceptChanges(store);
    }

    @Bean
    GetChanges getChanges(TodoStore store) {
        return new GetChanges(store);
    }

    @Bean
    TodoController todoController(AcceptChanges acceptChanges, GetChanges getChanges) {
        return new TodoController(acceptChanges, getChanges);
    }

    @Bean
    ApiErrors apiErrors() {
        return new ApiErrors();
    }

    @Bean
    JsonOnly jsonOnly() {
        return new JsonOnly();
    }

    /** Serve on 127.0.0.1, port PORT (default 8000), database TODO_DB (default todo.db here): application.properties. */
    public static void main(String[] args) {
        SpringApplication.run(AppContainer.class, args);
    }
}
