package com.example.todo.dto;

import com.example.todo.model.TaskPriority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateTaskRequest(@NotBlank @Size(max = 200) String title,
                                @Size(max = 5000) String body,
                                TaskPriority priority,
                                Long categoryId) {}
