package com.example.todo.service;

import com.example.todo.dto.CategoryDto;
import com.example.todo.dto.CreateCategoryRequest;
import com.example.todo.model.Category;
import com.example.todo.model.User;
import com.example.todo.repository.CategoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.springframework.http.HttpStatus.FORBIDDEN;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@Service
public class CategoryService {
    private final CategoryRepository categoryRepository;
    private final CurrentUserService currentUserService;

    public CategoryService(CategoryRepository categoryRepository, CurrentUserService currentUserService) {
        this.categoryRepository = categoryRepository;
        this.currentUserService = currentUserService;
    }

    public List<CategoryDto> listMine() {
        User user = currentUserService.get();
        return categoryRepository.findByUserIdOrderByNameAsc(user.getId())
                .stream().map(c -> new CategoryDto(c.getId(), c.getName())).toList();
    }

    @Transactional
    public CategoryDto create(CreateCategoryRequest req) {
        User user = currentUserService.get();
        Category c = new Category();
        c.setName(req.name().trim());
        c.setUser(user);
        Category saved = categoryRepository.save(c);
        return new CategoryDto(saved.getId(), saved.getName());
    }

    @Transactional
    public void delete(Long id) {
        User user = currentUserService.get();
        Category c = categoryRepository.findById(id).orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Category not found"));
        if (!c.getUser().getId().equals(user.getId())) {
            throw new ResponseStatusException(FORBIDDEN, "Category access denied");
        }
        for (var task : c.getTasks()) {
            task.setCategory(null);
        }
        c.getTasks().clear();
        categoryRepository.delete(c);
    }
}
