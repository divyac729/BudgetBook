package com.example.finance.category;

import com.example.finance.user.AppUser;
import org.springframework.stereotype.Service;

@Service
public class CategoryService {
    private final CategoryRepository categoryRepository;

    public CategoryService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    public Category getOrCreate(AppUser user, String name) {
        String normalized = name == null || name.isBlank() ? "Uncategorized" : name.trim();
        return categoryRepository.findByUserAndNameIgnoreCase(user, normalized)
                .orElseGet(() -> categoryRepository.save(new Category(user, normalized, colorFor(normalized))));
    }

    private String colorFor(String name) {
        String[] colors = {"#0f766e", "#2563eb", "#dc2626", "#9333ea", "#ea580c", "#16a34a", "#4f46e5"};
        return colors[Math.abs(name.toLowerCase().hashCode()) % colors.length];
    }
}
