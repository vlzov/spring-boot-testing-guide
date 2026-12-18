package example.tasks;


public record TaskView(Long id, String title) {
    static TaskView from(Task task) {
        return new TaskView(task.getId(), task.getTitle());
    }
}
