package com.example.todo.service;

import com.example.todo.dto.CreateUserRequest;
import com.example.todo.dto.TaskDto;
import com.example.todo.dto.UserDto;
import com.example.todo.model.User;

import com.example.todo.model.UserRole;
import com.example.todo.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.FORBIDDEN;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@Service
public class UserAdminService {
    private final UserRepository userRepository;
    private final CurrentUserService currentUserService;
    private final PasswordEncoder passwordEncoder;
    private final TaskService taskService;

    public UserAdminService(UserRepository userRepository, CurrentUserService currentUserService,
                            PasswordEncoder passwordEncoder, TaskService taskService) {
        this.userRepository = userRepository;
        this.currentUserService = currentUserService;
        this.passwordEncoder = passwordEncoder;
        this.taskService = taskService;
    }

    public List<UserDto> listUsers() {

        requireAdmin();
        return userRepository.findAllByOrderByUsernameAsc().stream()
                .map(u -> new UserDto(u.getId(), u.getUsername()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TaskDto> listUserTasks(Long id) {
        requireAdmin();
        userRepository.findById(id).orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "User not found"));
        return taskService.listByUser(id);
    }

    @Transactional
    public UserDto createUser(CreateUserRequest req) {
        requireAdmin();

        if (userRepository.existsByUsername(req.username().trim())) {
            throw new ResponseStatusException(BAD_REQUEST, "Username already exists");
        }
        User user = new User();
        user.setUsername(req.username().trim());
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setRole(UserRole.USER);
        User saved = userRepository.save(user);
        return new UserDto(saved.getId(), saved.getUsername());
    }

    @Transactional
    public void deleteUser(Long id) {
        User admin = requireAdmin();
        User target = userRepository.findById(id).orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "User not found"));
        if (target.getId().equals(admin.getId())) {
            throw new ResponseStatusException(BAD_REQUEST, "Cannot delete yourself");
        }
        userRepository.delete(target);
    }

    private User requireAdmin() {
        User user = currentUserService.get();
        if (user.getRole() != UserRole.ADMIN) {
            throw new ResponseStatusException(FORBIDDEN, "Admin only");
        }
        return user;
    }
}
