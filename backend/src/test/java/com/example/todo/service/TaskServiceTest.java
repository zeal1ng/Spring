package com.example.todo.service;

import com.example.todo.dto.CreateTaskRequest;
import com.example.todo.dto.TaskDto;
import com.example.todo.dto.UpdateTaskRequest;
import com.example.todo.model.*;
import com.example.todo.repository.CategoryRepository;
import com.example.todo.repository.TaskRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.http.HttpStatus.*;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock
    private TaskRepository taskRepository;
    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private CurrentUserService currentUserService;

    @InjectMocks
    private TaskService taskService;

    private User user;
    private User otherUser;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(1L);
        user.setUsername("alice");
        user.setRole(UserRole.USER);

        otherUser = new User();
        otherUser.setId(2L);
        otherUser.setUsername("bob");
        otherUser.setRole(UserRole.USER);
    }

    @Test
    void createTask_savesTaskWithDefaultsAndOwner() {
        when(currentUserService.get()).thenReturn(user);
        when(taskRepository.save(any(TaskItem.class))).thenAnswer(inv -> {
            TaskItem t = inv.getArgument(0);
            t.setId(10L);
            return t;
        });

        TaskDto dto = taskService.create(new CreateTaskRequest("  Buy milk  ", "2L", TaskPriority.HIGH, null));

        ArgumentCaptor<TaskItem> captor = ArgumentCaptor.forClass(TaskItem.class);
        verify(taskRepository).save(captor.capture());
        TaskItem saved = captor.getValue();

        assertEquals("Buy milk", saved.getTitle());
        assertEquals("2L", saved.getBody());
        assertEquals(TaskPriority.HIGH, saved.getPriority());
        assertEquals(TaskStatus.INCOMPLETED, saved.getStatus());
        assertSame(user, saved.getUser());
        assertNull(saved.getCategory());

        assertEquals(10L, dto.id());
        assertEquals("Buy milk", dto.title());
        assertEquals(TaskStatus.INCOMPLETED, dto.status());
        assertEquals(TaskPriority.HIGH, dto.priority());
    }

    @Test
    void listMine_mapsTasksAndOwnedCategory() {
        Category category = new Category();
        category.setId(5L);
        category.setName("Work");
        TaskItem task = new TaskItem();
        task.setId(10L);
        task.setTitle("Task");
        task.setStatus(TaskStatus.INCOMPLETED);
        task.setPriority(TaskPriority.NORMAL);
        task.setUser(user);
        task.setCategory(category);
        when(currentUserService.get()).thenReturn(user);
        when(taskRepository.findByUserIdOrderByCreatedAtDesc(1L)).thenReturn(List.of(task));

        TaskDto result = taskService.listMine().get(0);

        assertEquals("Task", result.title());
        assertEquals(5L, result.categoryId());
        assertEquals("Work", result.categoryName());
    }

    @Test
    void listByUser_mapsTasksOfRequestedUser() {
        Category category = new Category();
        category.setId(5L);
        category.setName("Work");
        TaskItem task = new TaskItem();
        task.setId(11L);
        task.setTitle("Bob task");
        task.setStatus(TaskStatus.INCOMPLETED);
        task.setPriority(TaskPriority.NORMAL);
        task.setUser(otherUser);
        task.setCategory(category);
        when(taskRepository.findByUserIdOrderByCreatedAtDesc(2L)).thenReturn(List.of(task));

        TaskDto result = taskService.listByUser(2L).get(0);

        assertEquals("Bob task", result.title());
        assertEquals(5L, result.categoryId());
        assertEquals("Work", result.categoryName());
    }

    @Test
    void createTask_withCategory_checksOwnership() {

        Category foreignCategory = new Category();
        foreignCategory.setId(5L);
        foreignCategory.setName("Work");
        foreignCategory.setUser(otherUser);

        when(currentUserService.get()).thenReturn(user);
        when(categoryRepository.findById(5L)).thenReturn(Optional.of(foreignCategory));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> taskService.create(new CreateTaskRequest("Task", null, null, 5L)));

        assertEquals(FORBIDDEN, ex.getStatusCode());
        verify(taskRepository, never()).save(any());
    }

    @Test
    void updateTask_notFoundForOtherUser() {
        when(currentUserService.get()).thenReturn(user);
        when(taskRepository.findByIdAndUserId(99L, 1L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> taskService.update(99L, new UpdateTaskRequest("x", null, null, null, null, null)));

        assertEquals(NOT_FOUND, ex.getStatusCode());
        verify(taskRepository, never()).save(any());
    }

    @Test
    void updateTask_changesStatusAndSetsCompletedAt() {
        TaskItem task = new TaskItem();
        task.setId(7L);
        task.setTitle("Old");
        task.setStatus(TaskStatus.INCOMPLETED);
        task.setUser(user);

        when(currentUserService.get()).thenReturn(user);
        when(taskRepository.findByIdAndUserId(7L, 1L)).thenReturn(Optional.of(task));
        when(taskRepository.save(any(TaskItem.class))).thenAnswer(inv -> inv.getArgument(0));

        TaskDto dto = taskService.update(7L,
                new UpdateTaskRequest(null, null, TaskStatus.COMPLETED, null, null, null));

        assertEquals(TaskStatus.COMPLETED, task.getStatus());
        assertNotNull(task.getCompletedAt());
        assertEquals(TaskStatus.COMPLETED, dto.status());
        assertNotNull(dto.completedAt());
    }

    @Test
    void toggleTask_switchesStatus() {
        TaskItem task = new TaskItem();
        task.setId(7L);
        task.setTitle("Task");
        task.setStatus(TaskStatus.INCOMPLETED);
        task.setUser(user);

        when(currentUserService.get()).thenReturn(user);
        when(taskRepository.findByIdAndUserId(7L, 1L)).thenReturn(Optional.of(task));
        when(taskRepository.save(any(TaskItem.class))).thenAnswer(inv -> inv.getArgument(0));

        TaskDto completed = taskService.toggle(7L);
        assertEquals(TaskStatus.COMPLETED, completed.status());
        assertNotNull(task.getCompletedAt());

        TaskDto incompleted = taskService.toggle(7L);
        assertEquals(TaskStatus.INCOMPLETED, incompleted.status());
        assertNull(task.getCompletedAt());
    }

    @Test
    void deleteTask_notFoundForOtherUser() {
        when(currentUserService.get()).thenReturn(user);
        when(taskRepository.findByIdAndUserId(55L, 1L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> taskService.delete(55L));

        assertEquals(NOT_FOUND, ex.getStatusCode());
        verify(taskRepository, never()).delete(any(TaskItem.class));
    }

    @Test
    void deleteTask_deletesOwnedTask() {
        TaskItem task = new TaskItem();
        task.setId(55L);
        task.setUser(user);
        when(currentUserService.get()).thenReturn(user);
        when(taskRepository.findByIdAndUserId(55L, 1L)).thenReturn(Optional.of(task));

        taskService.delete(55L);

        verify(taskRepository).delete(task);
    }
}
