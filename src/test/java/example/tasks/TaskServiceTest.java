package example.tasks;

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import java.util.Optional;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {
    @Mock
    TaskRepository repository;

    TaskService service;

    @BeforeEach
    void setUp() {
        service = new TaskService(repository);
    }

    @Test
    void stripsTitleBeforeSaving() {
        when(repository.save(any(Task.class)))
            .thenAnswer(call -> call.getArgument(0));

        TaskView result = service.create("  Write tests  ");

        assertEquals("Write tests", result.title());
        verify(repository).save(argThat(task ->
            "Write tests".equals(task.getTitle())));
    }

    @Test
    void acceptsExactlyOneHundredCharacters() {
        when(repository.save(any(Task.class)))
            .thenAnswer(call -> call.getArgument(0));
        String title = "x".repeat(100);
        assertEquals(title, service.create(title).title());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t", "\n"})
    void rejectsBlankTitle(String title) {
        assertThrows(IllegalArgumentException.class,
            () -> service.create(title));
        verifyNoInteractions(repository);
    }

    @Test
    void rejectsTitleLongerThanLimit() {
        assertThrows(IllegalArgumentException.class,
            () -> service.create("x".repeat(101)));
        verifyNoInteractions(repository);
    }

    @Test
    void missingTaskRaisesDomainError() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(TaskNotFoundException.class,
            () -> service.get(99L));
    }
}
