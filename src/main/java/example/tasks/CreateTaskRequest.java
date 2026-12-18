package example.tasks;

import jakarta.validation.constraints.*;

public record CreateTaskRequest(
    @NotBlank @Size(max = 100) String title
) {}
