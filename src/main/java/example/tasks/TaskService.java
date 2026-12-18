package example.tasks;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TaskService {
    private final TaskRepository repository;

    public TaskService(TaskRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public TaskView create(String title) {
        if (title == null || title.isBlank()
                || title.length() > 100) {
            throw new IllegalArgumentException("Invalid title");
        }
        Task saved = repository.save(new Task(title.strip()));
        return TaskView.from(saved);
    }

    @Transactional(readOnly = true)
    public TaskView get(long id) {
        return repository.findById(id)
            .map(TaskView::from)
            .orElseThrow(TaskNotFoundException::new);
    }
}
