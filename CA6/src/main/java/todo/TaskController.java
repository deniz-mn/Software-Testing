package todo;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.atomic.AtomicLong;

@RestController
public class TaskController {

    private final ConcurrentSkipListMap<Long, Task> tasks = new ConcurrentSkipListMap<>();
    private final AtomicLong nextId = new AtomicLong(1);

    @GetMapping("/tasks")
    public List<Task> getTasks() {
        return List.copyOf(tasks.values());
    }

    @PostMapping("/tasks")
    public ResponseEntity<?> createTask(@RequestBody(required = false) JsonNode request) {
        if (request == null
                || !request.isObject()
                || !request.has("title")
                || !request.get("title").isTextual()) {
            return ResponseEntity.badRequest().body(new ApiError("Title is required"));
        }

        String title = request.get("title").asText().strip();
        if (title.isEmpty()) {
            return ResponseEntity.badRequest().body(new ApiError("Title is required"));
        }

        Task task = new Task(nextId.getAndIncrement(), title);
        tasks.put(task.id(), task);
        return ResponseEntity.status(HttpStatus.CREATED).body(task);
    }

    @DeleteMapping("/tasks/{id}")
    public ResponseEntity<?> deleteTask(@PathVariable long id) {
        Task removed = tasks.remove(id);
        if (removed == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ApiError("Task not found"));
        }
        return ResponseEntity.noContent().build();
    }

    public record Task(long id, String title) {
    }

    public record ApiError(String error) {
    }
}
