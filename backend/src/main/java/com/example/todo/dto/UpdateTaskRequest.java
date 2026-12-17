package com.example.todo.dto;

import com.example.todo.model.TaskPriority;
import com.example.todo.model.TaskStatus;
import jakarta.validation.constraints.Size;

public record UpdateTaskRequest(@Size(max = 200) String title,
                                @Size(max = 5000) String body,
                                TaskStatus status,
                                TaskPriority priority,
                                Long categoryId,
                                Boolean clearCategory) {}
