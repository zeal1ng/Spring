package com.example.todo.controller;

import com.example.todo.dto.CreateUserRequest;
import com.example.todo.dto.TaskDto;
import com.example.todo.dto.UserDto;
import com.example.todo.service.UserAdminService;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserAdminController {
    private final UserAdminService userAdminService;

    public UserAdminController(UserAdminService userAdminService) {
        this.userAdminService = userAdminService;
    }

    @GetMapping
    public List<UserDto> list() {
        return userAdminService.listUsers();
    }

    @PostMapping
    public UserDto create(@Valid @RequestBody CreateUserRequest request) {
        return userAdminService.createUser(request);
    }

    @GetMapping("/{id}/tasks")
    public List<TaskDto> tasks(@PathVariable Long id) {
        return userAdminService.listUserTasks(id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        userAdminService.deleteUser(id);

        return ResponseEntity.noContent().build();
    }
}
