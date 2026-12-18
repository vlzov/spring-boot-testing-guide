package example.tasks;

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import org.springframework.context.annotation.Import;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.*;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.dao.DataIntegrityViolationException;

@DataJpaTest
@AutoConfigureTestDatabase(
    replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(PostgresTestConfig.class)
class TaskRepositoryIT {
    @Autowired
    TaskRepository repository;

    @Autowired
    TestEntityManager entityManager;

    @Test
    void readsTaskFromDatabase() {
        Task saved = repository.saveAndFlush(new Task("Read docs"));
        Long id = saved.getId();
        entityManager.clear();

        Task loaded = repository.findById(id).orElseThrow();

        assertEquals("Read docs", loaded.getTitle());
    }

    @Test
    void databaseRejectsBlankTitle() {
        assertThrows(DataIntegrityViolationException.class,
            () -> repository.saveAndFlush(new Task("   ")));
    }
}
