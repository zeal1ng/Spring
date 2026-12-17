package com.example.todo.service;

import com.example.todo.dto.CreateUserRequest;
import com.example.todo.dto.UserDto;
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
}
