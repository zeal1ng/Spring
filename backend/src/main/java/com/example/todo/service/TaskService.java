package com.example.todo.service;

import com.example.todo.dto.*;
import com.example.todo.model.*;
import com.example.todo.repository.CategoryRepository;
import com.example.todo.repository.TaskRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;

import static org.springframework.http.HttpStatus.*;

@Service
public class TaskService {
    private final TaskRepository taskRepository;
    private final CategoryRepository categoryRepository;
    private final CurrentUserService currentUserService;

    public TaskService(TaskRepository taskRepository, CategoryRepository categoryRepository, CurrentUserService currentUserService) {
        this.taskRepository = taskRepository;
        this.categoryRepository = categoryRepository;
        this.currentUserService = currentUserService;
    }

    @Transactional(readOnly = true)
    public List<TaskDto> listMine() {
        User user = currentUserService.get();

        return listByUser(user.getId());
    }

    @Transactional(readOnly = true)
    List<TaskDto> listByUser(Long userId) {
        return taskRepository.findByUserIdOrderByCreatedAtDesc(userId).stream().map(this::toDto).toList();
    }

    @Transactional

    public TaskDto create(CreateTaskRequest req) {
        User user = currentUserService.get();
        TaskItem task = new TaskItem();
        task.setTitle(req.title().trim());
        task.setBody(req.body());
        task.setPriority(req.priority() != null ? req.priority() : TaskPriority.NORMAL);
        task.setStatus(TaskStatus.INCOMPLETED);
        task.setUser(user);
        if (req.categoryId() != null) {
            task.setCategory(getOwnedCategory(req.categoryId(), user.getId()));
        }
        return toDto(taskRepository.save(task));
    }

    @Transactional
    public TaskDto update(Long id, UpdateTaskRequest req) {
        User user = currentUserService.get();
        TaskItem task = taskRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Task not found"));
        if (req.title() != null && !req.title().isBlank()) task.setTitle(req.title().trim());
        if (req.body() != null) task.setBody(req.body());
        if (req.priority() != null) task.setPriority(req.priority());
        if (req.status() != null) {
            task.setStatus(req.status());
            task.setCompletedAt(req.status() == TaskStatus.COMPLETED ? Instant.now() : null);
        }
        if (Boolean.TRUE.equals(req.clearCategory())) {
            task.setCategory(null);
        } else if (req.categoryId() != null) {
            task.setCategory(getOwnedCategory(req.categoryId(), user.getId()));
        }
        return toDto(taskRepository.save(task));
    }

    @Transactional
    public void delete(Long id) {
        User user = currentUserService.get();
        TaskItem task = taskRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Task not found"));
        taskRepository.delete(task);
    }

    @Transactional
    public TaskDto toggle(Long id) {
        User user = currentUserService.get();
        TaskItem task = taskRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Task not found"));
        if (task.getStatus() == TaskStatus.COMPLETED) {
            task.setStatus(TaskStatus.INCOMPLETED);
            task.setCompletedAt(null);
        } else {
            task.setStatus(TaskStatus.COMPLETED);
            task.setCompletedAt(Instant.now());
        }
        return toDto(taskRepository.save(task));
    }

    private Category getOwnedCategory(Long categoryId, Long userId) {
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResponseStatusException(BAD_REQUEST, "Category not found"));
        if (!category.getUser().getId().equals(userId)) {
            throw new ResponseStatusException(FORBIDDEN, "Category access denied");
        }
        return category;
    }

    private TaskDto toDto(TaskItem t) {
        return new TaskDto(t.getId(), t.getTitle(), t.getBody(), t.getStatus(), t.getPriority(),
                t.getCategory() != null ? t.getCategory().getId() : null,
                t.getCategory() != null ? t.getCategory().getName() : null,
                t.getCreatedAt(), t.getCompletedAt());
    }
}
