package com.example.todo.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class DtoValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    @Test
    void loginRequest_blankUsername_fails() {
        Set<ConstraintViolation<LoginRequest>> v = validator.validate(new LoginRequest(" ", "pass"));
        assertFalse(v.isEmpty());
        assertTrue(v.stream().anyMatch(x -> x.getPropertyPath().toString().equals("username")));
    }

    @Test
    void loginRequest_blankPassword_fails() {
        Set<ConstraintViolation<LoginRequest>> v = validator.validate(new LoginRequest("user", ""));
        assertFalse(v.isEmpty());
        assertTrue(v.stream().anyMatch(x -> x.getPropertyPath().toString().equals("password")));
    }

    @Test
    void createUserRequest_tooShortUsername_fails() {
        Set<ConstraintViolation<CreateUserRequest>> v = validator.validate(new CreateUserRequest("ab", "secret123"));
        assertFalse(v.isEmpty());
        assertTrue(v.stream().anyMatch(x -> x.getPropertyPath().toString().equals("username")));
    }

    @Test
    void createUserRequest_tooShortPassword_fails() {
        Set<ConstraintViolation<CreateUserRequest>> v = validator.validate(new CreateUserRequest("alice", "123"));
        assertFalse(v.isEmpty());
        assertTrue(v.stream().anyMatch(x -> x.getPropertyPath().toString().equals("password")));
    }

    @Test
    void createUserRequest_valid_passes() {
        Set<ConstraintViolation<CreateUserRequest>> v = validator.validate(new CreateUserRequest("alice", "secret123"));
        assertTrue(v.isEmpty());
    }

    @Test
    void createTaskRequest_blankTitle_fails() {
        Set<ConstraintViolation<CreateTaskRequest>> v = validator.validate(new CreateTaskRequest("  ", "body", null, null));
        assertFalse(v.isEmpty());
        assertTrue(v.stream().anyMatch(x -> x.getPropertyPath().toString().equals("title")));
    }

    @Test
    void createTaskRequest_valid_passes() {
        Set<ConstraintViolation<CreateTaskRequest>> v = validator.validate(new CreateTaskRequest("Do it", "body", null, null));
        assertTrue(v.isEmpty());
    }
}
