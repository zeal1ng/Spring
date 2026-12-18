package com.example.todo.integration;

import com.example.todo.model.User;
import com.example.todo.model.UserRole;
import com.example.todo.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
@TestPropertySource(properties = "spring.jpa.hibernate.ddl-auto=create-drop")
class ApiIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @LocalServerPort
    private int port;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void seedUsers() {
        userRepository.deleteAll();
        userRepository.flush();
        userRepository.saveAll(java.util.List.of(createUser("alice"), createUser("bob")));
        userRepository.flush();
    }

    @Test
    void loginCreateCategoryAndTaskToggleStatusAndLogout() {
        String token = login("alice");
        assertNotNull(token);

        long categoryId = given().port(port)
                .header("Authorization", bearer(token))
                .contentType("application/json")
                .body(Map.of("name", "Work"))
                .when().post("/api/categories")
                .then().statusCode(200)
                .body("name", equalTo("Work"))
                .extract().path("id");

        long taskId = given().port(port)
                .header("Authorization", bearer(token))
                .contentType("application/json")
                .body(Map.of("title", "Integration task", "body", "Verify full flow",
                        "priority", "HIGH", "categoryId", categoryId))
                .when().post("/api/tasks")
                .then().statusCode(200)
                .body("title", equalTo("Integration task"))
                .body("status", equalTo("INCOMPLETED"))
                .body("categoryName", equalTo("Work"))
                .extract().path("id");

        given().port(port)
                .header("Authorization", bearer(token))
                .when().patch("/api/tasks/{id}/toggle", taskId)
                .then().statusCode(200)
                .body("status", equalTo("COMPLETED"))
                .body("completedAt", notNullValue());

        given().port(port)
                .when().post("/api/auth/logout")
                .then().statusCode(200)
                .body("message", equalTo("Logged out"));
    }

    @Test
    void tasksAreIsolatedBetweenUsersAndUnauthenticatedRequestsAreRejected() {
        String aliceToken = login("alice");
        String bobToken = login("bob");
        long bobsTaskId = given().port(port)
                .header("Authorization", bearer(bobToken))
                .contentType("application/json")
                .body(Map.of("title", "Bob private task"))
                .when().post("/api/tasks")
                .then().statusCode(200)
                .extract().path("id");

        given().port(port)
                .header("Authorization", bearer(aliceToken))
                .when().get("/api/tasks")
                .then().statusCode(200)
                .body("id", not(hasItem((int) bobsTaskId)));

        given().port(port)
                .header("Authorization", bearer(aliceToken))
                .contentType("application/json")
                .body(Map.of("title", "Attempted edit"))
                .when().put("/api/tasks/{id}", bobsTaskId)
                .then().statusCode(404);

        given().port(port)
                .when().get("/api/tasks")
                .then().statusCode(401)
                .body("message", equalTo("Не авторизован"));
    }

    private String login(String username) {
        return given().port(port)
                .contentType("application/json")
                .body(Map.of("username", username, "password", "password"))
                .when().post("/api/auth/login")
                .then().statusCode(200)
                .extract().path("token");
    }

    private User createUser(String username) {
        User user = new User();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode("password"));
        user.setRole(UserRole.USER);
        return user;
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
