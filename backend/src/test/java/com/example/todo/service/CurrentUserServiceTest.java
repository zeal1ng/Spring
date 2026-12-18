package com.example.todo.service;

import com.example.todo.model.User;
import com.example.todo.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;
import static org.springframework.http.HttpStatus.UNAUTHORIZED;

@ExtendWith(MockitoExtension.class)
class CurrentUserServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CurrentUserService currentUserService;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void get_withoutAuthentication_throwsUnauthorized() {
        SecurityContextHolder.clearContext();

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, currentUserService::get);

        assertEquals(UNAUTHORIZED, exception.getStatusCode());
        verifyNoInteractions(userRepository);
    }

    @Test
    void get_withNullAuthenticationName_throwsUnauthorized() {
        Authentication authentication = mock(Authentication.class);
        when(authentication.getName()).thenReturn(null);
        SecurityContextHolder.getContext().setAuthentication(authentication);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, currentUserService::get);

        assertEquals(UNAUTHORIZED, exception.getStatusCode());
        verifyNoInteractions(userRepository);
    }

    @Test
    void get_whenUserDoesNotExist_throwsUnauthorized() {
        Authentication authentication = mock(Authentication.class);
        when(authentication.getName()).thenReturn("missing");
        SecurityContextHolder.getContext().setAuthentication(authentication);
        when(userRepository.findByUsername("missing")).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(ResponseStatusException.class, currentUserService::get);

        assertEquals(UNAUTHORIZED, exception.getStatusCode());
    }

    @Test
    void get_returnsAuthenticatedUser() {
        Authentication authentication = mock(Authentication.class);
        User user = new User();
        user.setUsername("alice");
        when(authentication.getName()).thenReturn("alice");
        SecurityContextHolder.getContext().setAuthentication(authentication);
        when(userRepository.findByUsername("alice")).thenReturn(Optional.of(user));

        assertSame(user, currentUserService.get());
    }
}
