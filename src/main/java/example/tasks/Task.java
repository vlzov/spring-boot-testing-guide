package example.tasks;

import jakarta.persistence.*;

@Entity
@Table(name = "tasks")
public class Task {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String title;

    protected Task() {}

    public Task(String title) { this.title = title; }
    public Long getId() { return id; }
    public String getTitle() { return title; }
}
