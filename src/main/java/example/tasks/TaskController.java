package example.tasks;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import java.net.URI;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/tasks")
public class TaskController {
    private final TaskService service;

    public TaskController(TaskService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<TaskView> create(
            @Valid @RequestBody CreateTaskRequest request) {
        TaskView task = service.create(request.title());
        return ResponseEntity
            .created(URI.create("/tasks/" + task.id()))
            .body(task);
    }

    @GetMapping("/{id}")
    public TaskView get(@PathVariable("id") long id) {
        return service.get(id);
    }
}
