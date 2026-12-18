package example.tasks;

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import org.springframework.context.annotation.Import;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.*;
import org.springframework.http.MediaType;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@WebMvcTest(TaskController.class)
@Import(ApiErrors.class)
class TaskControllerTest {
    @Autowired
    MockMvc mvc;

    @MockitoBean
    TaskService service;

    @Test
    void createsTaskAndReturnsLocation() throws Exception {
        when(service.create("Read docs"))
            .thenReturn(new TaskView(7L, "Read docs"));

        mvc.perform(post("/tasks")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"title":"Read docs"}
                    """))
            .andExpect(status().isCreated())
            .andExpect(header().string("Location", "/tasks/7"))
            .andExpect(jsonPath("$.id").value(7))
            .andExpect(jsonPath("$.title").value("Read docs"));
    }

    @Test
    void rejectsBlankInputBeforeCallingService() throws Exception {
        mvc.perform(post("/tasks")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"title":"   "}
                    """))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }
}
