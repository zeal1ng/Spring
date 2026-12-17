package com.example.todo.dto;

import com.example.todo.model.TaskPriority;
import com.example.todo.model.TaskStatus;
import java.time.Instant;

public record TaskDto(Long id, String title, String body, TaskStatus status, TaskPriority priority,
                      Long categoryId, String categoryName, Instant createdAt, Instant completedAt) {}
