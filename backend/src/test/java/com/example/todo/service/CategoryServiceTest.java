package com.example.todo.service;

import com.example.todo.dto.CategoryDto;
import com.example.todo.dto.CreateCategoryRequest;
import com.example.todo.model.Category;
import com.example.todo.model.TaskItem;
import com.example.todo.model.User;
import com.example.todo.model.UserRole;
import com.example.todo.repository.CategoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.http.HttpStatus.*;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private CurrentUserService currentUserService;
    @InjectMocks
    private CategoryService categoryService;

    private User user;
    private User other;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(1L);
        user.setUsername("alice");
        user.setRole(UserRole.USER);
        other = new User();
        other.setId(2L);
        other.setUsername("bob");
        other.setRole(UserRole.USER);
    }

    @Test
    void create_trimsNameAndAssignsOwner() {
        when(currentUserService.get()).thenReturn(user);
        when(categoryRepository.save(any(Category.class))).thenAnswer(inv -> {
            Category c = inv.getArgument(0);
            c.setId(11L);
            return c;
        });

        CategoryDto dto = categoryService.create(new CreateCategoryRequest("  Work  "));

        ArgumentCaptor<Category> captor = ArgumentCaptor.forClass(Category.class);
        verify(categoryRepository).save(captor.capture());
        assertEquals("Work", captor.getValue().getName());
        assertSame(user, captor.getValue().getUser());
        assertEquals(11L, dto.id());
        assertEquals("Work", dto.name());
    }

    @Test
    void listMine_mapsOwnedCategories() {
        Category category = new Category();
        category.setId(3L);
        category.setName("Work");
        category.setUser(user);
        when(currentUserService.get()).thenReturn(user);
        when(categoryRepository.findByUserIdOrderByNameAsc(1L)).thenReturn(java.util.List.of(category));

        assertEquals(java.util.List.of(new CategoryDto(3L, "Work")), categoryService.listMine());
    }

    @Test
    void delete_notFound_throws() {
        when(currentUserService.get()).thenReturn(user);
        when(categoryRepository.findById(9L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> categoryService.delete(9L));

        assertEquals(NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void delete_foreignCategory_forbidden() {
        Category c = new Category();
        c.setId(9L);
        c.setName("x");
        c.setUser(other);
        when(currentUserService.get()).thenReturn(user);
        when(categoryRepository.findById(9L)).thenReturn(Optional.of(c));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> categoryService.delete(9L));

        assertEquals(FORBIDDEN, ex.getStatusCode());
        verify(categoryRepository, never()).delete(any());
    }

    @Test
    void delete_clearsTaskLinksThenDeletes() {
        Category c = new Category();
        c.setId(9L);
        c.setName("Work");
        c.setUser(user);
        TaskItem t1 = new TaskItem();
        t1.setId(1L);
        t1.setCategory(c);
        TaskItem t2 = new TaskItem();
        t2.setId(2L);
        t2.setCategory(c);
        c.getTasks().addAll(new ArrayList<>(java.util.List.of(t1, t2)));

        when(currentUserService.get()).thenReturn(user);
        when(categoryRepository.findById(9L)).thenReturn(Optional.of(c));

        categoryService.delete(9L);

        assertNull(t1.getCategory());
        assertNull(t2.getCategory());
        assertTrue(c.getTasks().isEmpty());
        verify(categoryRepository).delete(c);
    }
}
