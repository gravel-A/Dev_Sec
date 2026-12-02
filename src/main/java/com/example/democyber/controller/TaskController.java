package com.example.democyber.controller;

import com.example.democyber.model.Task;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * REST controller exposing health welcome endpoint and a minimal in-memory Task API.
 */
@RestController
public class TaskController {

    private final Map<Long, Task> store = new ConcurrentHashMap<>();
    private final AtomicLong idGenerator = new AtomicLong(1);

    public TaskController() {
        long firstId = idGenerator.getAndIncrement();
        store.put(firstId, new Task(firstId, "Set up DevSecOps pipeline", true));
    }

    @GetMapping("/")
    public Map<String, String> home() {
        return Map.of(
                "application", "democyber",
                "status", "running"
        );
    }

    @GetMapping("/api/tasks")
    public List<Task> listTasks() {
        return new ArrayList<>(store.values());
    }

    @PostMapping("/api/tasks")
    public ResponseEntity<Task> createTask(@RequestBody CreateTaskRequest request) {
        if (request == null || request.title() == null || request.title().isBlank()) {
            return ResponseEntity.badRequest().build();
        }
        String sanitizedTitle = request.title().trim();
        long id = idGenerator.getAndIncrement();
        Task created = new Task(id, sanitizedTitle, false);
        store.put(id, created);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @DeleteMapping("/api/tasks/{id}")
    public ResponseEntity<Void> deleteTask(@PathVariable long id) {
        Task removed = store.remove(id);
        if (removed == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.noContent().build();
    }

    public record CreateTaskRequest(String title) {
    }
}
