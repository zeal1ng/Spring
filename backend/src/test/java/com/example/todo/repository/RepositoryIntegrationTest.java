package com.example.todo.repository;

import com.example.todo.model.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.TestPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@Testcontainers
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@TestPropertySource(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
class RepositoryIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private TestEntityManager em;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private TaskRepository taskRepository;

    @Test
    void contextStarts_andSchemaMigrated() {
        assertTrue(postgres.isRunning());
        assertNotNull(em.getEntityManager());
    }

    @Test
    void userRepository_uniqueUsernameConstraint_enforcedByDb() {
        User u1 = new User();
        u1.setUsername("alice");
        u1.setPasswordHash("hash");
        u1.setRole(UserRole.USER);
        userRepository.saveAndFlush(u1);

        User u2 = new User();
        u2.setUsername("alice");
        u2.setPasswordHash("hash2");
        u2.setRole(UserRole.USER);

        assertThrows(DataIntegrityViolationException.class, () -> userRepository.saveAndFlush(u2));
    }

    @Test
    void taskRepository_findByUser_filtersAndOrdersByCreatedAtDesc() throws Exception {
        User alice = persistUser("alice");
        User bob = persistUser("bob");

        TaskItem t1 = persistTask(alice, "first", null, Instant.parse("2026-01-01T10:00:00Z"));
        Thread.sleep(5);
        TaskItem t2 = persistTask(alice, "second", null, Instant.parse("2026-01-02T10:00:00Z"));
        TaskItem t3 = persistTask(bob, "bob-task", null, Instant.parse("2026-01-03T10:00:00Z"));

        List<TaskItem> aliceTasks = taskRepository.findByUserIdOrderByCreatedAtDesc(alice.getId());
        List<TaskItem> bobTasks = taskRepository.findByUserIdOrderByCreatedAtDesc(bob.getId());

        assertEquals(2, aliceTasks.size());
        assertEquals("second", aliceTasks.get(0).getTitle());
        assertEquals("first", aliceTasks.get(1).getTitle());
        assertEquals(1, bobTasks.size());
        assertEquals("bob-task", bobTasks.get(0).getTitle());
        assertTrue(taskRepository.findByIdAndUserId(t2.getId(), bob.getId()).isEmpty());
        assertTrue(taskRepository.findByIdAndUserId(t3.getId(), alice.getId()).isEmpty());
        assertTrue(taskRepository.findByIdAndUserId(t1.getId(), alice.getId()).isPresent());
    }

    @Test
    void taskRepository_paginationAndFiltering_workAgainstPostgres() {
        User alice = persistUser("alice2");
        for (int i = 1; i <= 5; i++) {
            TaskItem t = new TaskItem();
            t.setTitle("task-" + i);
            t.setStatus(i % 2 == 0 ? TaskStatus.COMPLETED : TaskStatus.INCOMPLETED);
            t.setPriority(TaskPriority.NORMAL);
            t.setUser(alice);
            t.setCreatedAt(Instant.parse("2026-02-0" + i + "T10:00:00Z"));
            taskRepository.save(t);
        }
        taskRepository.flush();

        Page<TaskItem> page1 = taskRepository.findAll(
                (root, q, cb) -> cb.and(
                        cb.equal(root.get("user").get("id"), alice.getId()),
                        cb.equal(root.get("status"), TaskStatus.INCOMPLETED)
                ),
                PageRequest.of(0, 2, Sort.by(Sort.Direction.DESC, "createdAt")));
        Page<TaskItem> page2 = taskRepository.findAll(
                (root, q, cb) -> cb.and(
                        cb.equal(root.get("user").get("id"), alice.getId()),
                        cb.equal(root.get("status"), TaskStatus.INCOMPLETED)
                ),
                PageRequest.of(1, 2, Sort.by(Sort.Direction.DESC, "createdAt")));

        assertEquals(3, page1.getTotalElements());
        assertEquals(2, page1.getContent().size());
        assertEquals("task-5", page1.getContent().get(0).getTitle());
        assertEquals("task-3", page1.getContent().get(1).getTitle());
        assertEquals(1, page2.getContent().size());
        assertEquals("task-1", page2.getContent().get(0).getTitle());
    }

    @Test
    void deletingUser_cascadesToCategoriesAndTasks() {
        User alice = persistUser("cascade-user");
        Category cat = new Category();
        cat.setName("Home");
        cat.setUser(alice);
        categoryRepository.saveAndFlush(cat);

        TaskItem task = new TaskItem();
        task.setTitle("Cascade task");
        task.setStatus(TaskStatus.INCOMPLETED);
        task.setPriority(TaskPriority.NORMAL);
        task.setUser(alice);
        task.setCategory(cat);
        taskRepository.saveAndFlush(task);

        Long userId = alice.getId();
        Long catId = cat.getId();
        Long taskId = task.getId();

        userRepository.deleteById(userId);
        userRepository.flush();
        em.clear();

        assertTrue(userRepository.findById(userId).isEmpty());
        assertTrue(categoryRepository.findById(catId).isEmpty());
        assertTrue(taskRepository.findById(taskId).isEmpty());
    }

    @Test
    void deletingCategory_nullifiesTaskCategory_dueToServicePatternIsNotDbCascade() {
        User alice = persistUser("cat-null-user");
        Category cat = new Category();
        cat.setName("Work");
        cat.setUser(alice);
        categoryRepository.saveAndFlush(cat);

        TaskItem task = new TaskItem();
        task.setTitle("Linked");
        task.setStatus(TaskStatus.INCOMPLETED);
        task.setPriority(TaskPriority.NORMAL);
        task.setUser(alice);
        task.setCategory(cat);
        taskRepository.saveAndFlush(task);

        // emulate service behavior: clear FK before delete
        task.setCategory(null);
        taskRepository.saveAndFlush(task);
        categoryRepository.deleteById(cat.getId());
        categoryRepository.flush();
        em.clear();

        TaskItem reloaded = taskRepository.findById(task.getId()).orElseThrow();
        assertNull(reloaded.getCategory());
    }

    @Test
    void categoryRepository_findByUser_filters() {
        User alice = persistUser("c-alice");
        User bob = persistUser("c-bob");
        Category c1 = new Category(); c1.setName("A"); c1.setUser(alice);
        Category c2 = new Category(); c2.setName("B"); c2.setUser(alice);
        Category c3 = new Category(); c3.setName("C"); c3.setUser(bob);
        categoryRepository.saveAll(List.of(c1, c2, c3));
        categoryRepository.flush();

        List<Category> aliceCats = categoryRepository.findByUserIdOrderByNameAsc(alice.getId());
        assertEquals(2, aliceCats.size());
        assertEquals("A", aliceCats.get(0).getName());
        assertEquals("B", aliceCats.get(1).getName());
    }

    private User persistUser(String username) {
        User u = new User();
        u.setUsername(username);
        u.setPasswordHash("hash");
        u.setRole(UserRole.USER);
        return userRepository.saveAndFlush(u);
    }

    private TaskItem persistTask(User owner, String title, Category category, Instant createdAt) {
        TaskItem t = new TaskItem();
        t.setTitle(title);
        t.setStatus(TaskStatus.INCOMPLETED);
        t.setPriority(TaskPriority.NORMAL);
        t.setUser(owner);
        t.setCategory(category);
        t.setCreatedAt(createdAt);
        return taskRepository.saveAndFlush(t);
    }
}
