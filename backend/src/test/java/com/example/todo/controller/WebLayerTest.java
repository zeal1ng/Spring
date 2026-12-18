package com.example.todo.controller;

import com.example.todo.config.SecurityConfig;
import com.example.todo.security.AppUserDetailsService;
import com.example.todo.security.JwtAuthFilter;
import com.example.todo.security.JwtService;
import com.example.todo.service.AuthService;
import com.example.todo.service.CategoryService;
import com.example.todo.service.TaskService;
import com.example.todo.service.UserAdminService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {AuthController.class, TaskController.class, CategoryController.class, UserAdminController.class})
@Import({SecurityConfig.class, JwtAuthFilter.class})
class WebLayerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AuthService authService;
    @MockBean
    private TaskService taskService;
    @MockBean
    private CategoryService categoryService;
    @MockBean
    private UserAdminService userAdminService;
    @MockBean
    private JwtService jwtService;
    @MockBean
    private AppUserDetailsService appUserDetailsService;

    @Test
    void login_valid_returns200AndJson() throws Exception {
        when(authService.login(any())).thenReturn(new com.example.todo.dto.AuthResponse("tok", "admin", "ADMIN"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"secret\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("tok"))
                .andExpect(jsonPath("$.username").value("admin"))
                .andExpect(jsonPath("$.role").value("ADMIN"));
    }

    @Test
    void login_invalidDto_returns400() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"\",\"password\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.errors.username").exists())
                .andExpect(jsonPath("$.errors.password").exists());

        verifyNoInteractions(authService);
    }

    @Test
    void login_badCredentials_returns401() throws Exception {
        when(authService.login(any())).thenThrow(new BadCredentialsException("bad"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"wrong\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void tasks_withoutAuth_returns401() throws Exception {
        mockMvc.perform(get("/api/tasks"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    @WithMockUser(username = "alice", roles = "USER")
    void tasks_withUserRole_returns200() throws Exception {
        when(taskService.listMine()).thenReturn(List.of());

        mockMvc.perform(get("/api/tasks"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    @WithMockUser(username = "alice", roles = "USER")
    void createTask_invalidDto_returns400() throws Exception {
        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"  \",\"body\":\"x\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").exists());

        verifyNoInteractions(taskService);
    }

    @Test
    @WithMockUser(username = "alice", roles = "USER")
    void createTask_valid_returns200AndBody() throws Exception {
        var dto = new com.example.todo.dto.TaskDto(1L, "T", "B", com.example.todo.model.TaskStatus.INCOMPLETED,
                com.example.todo.model.TaskPriority.NORMAL, null, null, null, null);
        when(taskService.create(any())).thenReturn(dto);

        mockMvc.perform(post("/api/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"T\",\"body\":\"B\",\"priority\":\"NORMAL\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("T"))
                .andExpect(jsonPath("$.status").value("INCOMPLETED"));
    }

    @Test
    @WithMockUser(username = "alice", roles = "USER")
    void getMissingTask_returns404() throws Exception {
        when(taskService.update(eq(99L), any())).thenThrow(new ResponseStatusException(NOT_FOUND, "Task not found"));

        mockMvc.perform(put("/api/tasks/99")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"X\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Task not found"));
    }

    @Test
    @WithMockUser(username = "alice", roles = "USER")
    void deleteTask_returns204() throws Exception {
        doNothing().when(taskService).delete(5L);

        mockMvc.perform(delete("/api/tasks/5"))
                .andExpect(status().isNoContent());

        verify(taskService).delete(5L);
    }

    @Test
    @WithMockUser(username = "alice", roles = "USER")
    void adminEndpoint_asUser_returns403() throws Exception {
        mockMvc.perform(get("/api/users"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").exists());

        verifyNoInteractions(userAdminService);
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void adminEndpoint_asAdmin_returns200() throws Exception {
        when(userAdminService.listUsers()).thenReturn(List.of(new com.example.todo.dto.UserDto(1L, "admin")));

        mockMvc.perform(get("/api/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].username").value("admin"));
    }

    @Test
    @WithMockUser(username = "alice", roles = "USER")
    void employeeTasks_asUser_returns403() throws Exception {
        mockMvc.perform(get("/api/users/2/tasks"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").exists());

        verifyNoInteractions(userAdminService);
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void employeeTasks_asAdmin_returns200() throws Exception {
        when(userAdminService.listUserTasks(2L)).thenReturn(List.of(
                new com.example.todo.dto.TaskDto(7L, "Task", null, com.example.todo.model.TaskStatus.INCOMPLETED,
                        com.example.todo.model.TaskPriority.NORMAL, null, null, null, null)));

        mockMvc.perform(get("/api/users/2/tasks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(7))
                .andExpect(jsonPath("$[0].title").value("Task"));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void employeeTasks_missingUser_returns404() throws Exception {
        when(userAdminService.listUserTasks(99L)).thenThrow(new ResponseStatusException(NOT_FOUND, "User not found"));

        mockMvc.perform(get("/api/users/99/tasks"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("User not found"));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void createUser_invalidDto_returns400() throws Exception {

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"ab\",\"password\":\"123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.username").exists())
                .andExpect(jsonPath("$.errors.password").exists());
    }

    @Test
    @WithMockUser(username = "alice", roles = "USER")
    void accessOtherUsersCategory_forbiddenFromService_returns403() throws Exception {
        doThrow(new ResponseStatusException(org.springframework.http.HttpStatus.FORBIDDEN, "Category access denied"))
                .when(categoryService).delete(10L);

        mockMvc.perform(delete("/api/categories/10"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Category access denied"));
    }

    @Test
    void logout_returns200() throws Exception {
        mockMvc.perform(post("/api/auth/logout"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Logged out"));
    }
}
