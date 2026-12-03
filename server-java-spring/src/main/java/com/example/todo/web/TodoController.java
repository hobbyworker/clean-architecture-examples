package com.example.todo.web;

import com.example.todo.domain.AcceptChanges;
import com.example.todo.domain.GetChanges;
import com.example.todo.web.ApiModels.ChangesBody;
import com.example.todo.web.ApiModels.HealthBody;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** The routes of spec/openapi.yaml, given the use cases they call. The composition root decides the store behind them. */
@RestController
public final class TodoController {

    private final AcceptChanges acceptChanges;
    private final GetChanges getChanges;

    public TodoController(AcceptChanges acceptChanges, GetChanges getChanges) {
        this.acceptChanges = acceptChanges;
        this.getChanges = getChanges;
    }

    @GetMapping("/health")
    HealthBody health() {
        return new HealthBody("ok");
    }

    @GetMapping("/todos/changes")
    ChangesBody changes(@RequestParam(name = "since", required = false) String since) {
        return ApiMapper.toApi(getChanges.execute(ApiMapper.since(since)));
    }

    // Only a JSON body: Spring would also read a form into the map.
    @PostMapping(path = "/todos/changes", consumes = {MediaType.APPLICATION_JSON_VALUE, "application/*+json"})
    ChangesBody push(@RequestBody Map<String, Object> body) {
        // Read the whole request before the use case runs: a bad field anywhere is invalid_request, never a half push.
        return ApiMapper.toApi(acceptChanges.execute(ApiMapper.toDomain(body)));
    }
}
