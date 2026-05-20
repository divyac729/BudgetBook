package com.example.finance.category;

import com.example.finance.config.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/categories")
public class CategoryController {
    private final CurrentUser currentUser;
    private final CategoryRepository categoryRepository;

    public CategoryController(CurrentUser currentUser, CategoryRepository categoryRepository) {
        this.currentUser = currentUser;
        this.categoryRepository = categoryRepository;
    }

    @GetMapping
    public List<CategoryResponse> list(Authentication authentication) {
        return categoryRepository.findAllByUserOrderByName(currentUser.get(authentication)).stream()
                .map(CategoryResponse::from)
                .toList();
    }

    @PostMapping
    public CategoryResponse create(@Valid @RequestBody CategoryRequest request, Authentication authentication) {
        var user = currentUser.get(authentication);
        return CategoryResponse.from(categoryRepository.save(new Category(user, request.name(), request.color())));
    }

    public record CategoryRequest(@NotBlank String name, @NotBlank String color) {
    }

    public record CategoryResponse(Long id, String name, String color) {
        static CategoryResponse from(Category category) {
            return new CategoryResponse(category.getId(), category.getName(), category.getColor());
        }
    }
}
