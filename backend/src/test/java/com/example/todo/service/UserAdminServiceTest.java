package com.example.todo.service;

import com.example.todo.dto.CreateUserRequest;
import com.example.todo.dto.TaskDto;
import com.example.todo.dto.UserDto;

import com.example.todo.model.TaskPriority;
import com.example.todo.model.TaskStatus;
import com.example.todo.model.User;
import com.example.todo.model.UserRole;

import com.example.todo.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.http.HttpStatus.*;

@ExtendWith(MockitoExtension.class)
class UserAdminServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private CurrentUserService currentUserService;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private TaskService taskService;
    @InjectMocks
    private UserAdminService userAdminService;


    private User admin;
    private User regular;

    @BeforeEach
    void setUp() {
        admin = new User();
        admin.setId(1L);
        admin.setUsername("admin");
        admin.setRole(UserRole.ADMIN);

        regular = new User();
        regular.setId(2L);
        regular.setUsername("user");
        regular.setRole(UserRole.USER);
    }

    @Test
    void createUser_adminCreatesUser_encodesPassword() {
        when(currentUserService.get()).thenReturn(admin);
        when(userRepository.existsByUsername("alice")).thenReturn(false);
        when(passwordEncoder.encode("secret123")).thenReturn("HASH");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(10L);
            return u;
        });

        UserDto dto = userAdminService.createUser(new CreateUserRequest(" alice ", "secret123"));

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User saved = captor.getValue();
        assertEquals("alice", saved.getUsername());
        assertEquals("HASH", saved.getPasswordHash());
        assertEquals(UserRole.USER, saved.getRole());
        assertEquals(10L, dto.id());
        assertEquals("alice", dto.username());
    }

    @Test
    void listUsers_adminReturnsUserDtos() {
        when(currentUserService.get()).thenReturn(admin);
        when(userRepository.findAllByOrderByUsernameAsc()).thenReturn(List.of(admin, regular));

        assertEquals(List.of(new UserDto(1L, "admin"), new UserDto(2L, "user")),
                userAdminService.listUsers());
    }

    @Test
    void listUserTasks_adminReturnsSelectedUserTasks() {
        TaskDto task = new TaskDto(10L, "Task", null, TaskStatus.INCOMPLETED, TaskPriority.NORMAL,
                null, null, null, null);
        when(currentUserService.get()).thenReturn(admin);
        when(userRepository.findById(2L)).thenReturn(Optional.of(regular));
        when(taskService.listByUser(2L)).thenReturn(List.of(task));

        assertEquals(List.of(task), userAdminService.listUserTasks(2L));
    }

    @Test
    void listUserTasks_nonAdmin_forbidden() {
        when(currentUserService.get()).thenReturn(regular);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> userAdminService.listUserTasks(2L));

        assertEquals(FORBIDDEN, ex.getStatusCode());
        verifyNoInteractions(taskService);
        verify(userRepository, never()).findById(any());
    }

    @Test
    void listUserTasks_notFound_throws() {
        when(currentUserService.get()).thenReturn(admin);
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> userAdminService.listUserTasks(99L));

        assertEquals(NOT_FOUND, ex.getStatusCode());
        verifyNoInteractions(taskService);
    }

    @Test
    void createUser_duplicateUsername_throwsBadRequest() {

        when(currentUserService.get()).thenReturn(admin);
        when(userRepository.existsByUsername("alice")).thenReturn(true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> userAdminService.createUser(new CreateUserRequest("alice", "secret123")));

        assertEquals(BAD_REQUEST, ex.getStatusCode());
        verify(userRepository, never()).save(any());
    }

    @Test
    void createUser_nonAdmin_forbidden() {
        when(currentUserService.get()).thenReturn(regular);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> userAdminService.createUser(new CreateUserRequest("alice", "secret123")));

        assertEquals(FORBIDDEN, ex.getStatusCode());
        verifyNoInteractions(passwordEncoder);
        verify(userRepository, never()).save(any());
    }

    @Test
    void deleteUser_cannotDeleteSelf_throwsBadRequest() {
        when(currentUserService.get()).thenReturn(admin);
        when(userRepository.findById(1L)).thenReturn(Optional.of(admin));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> userAdminService.deleteUser(1L));

        assertEquals(BAD_REQUEST, ex.getStatusCode());
        verify(userRepository, never()).delete(any());
    }

    @Test
    void deleteUser_notFound_throws() {
        when(currentUserService.get()).thenReturn(admin);
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> userAdminService.deleteUser(99L));

        assertEquals(NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void deleteUser_adminDeletesAnotherUser() {
        when(currentUserService.get()).thenReturn(admin);
        when(userRepository.findById(2L)).thenReturn(Optional.of(regular));

        userAdminService.deleteUser(2L);

        verify(userRepository).delete(regular);
    }
}
