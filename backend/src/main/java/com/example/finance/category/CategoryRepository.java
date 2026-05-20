package com.example.finance.category;

import com.example.finance.user.AppUser;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryRepository extends JpaRepository<Category, Long> {
    List<Category> findAllByUserOrderByName(AppUser user);

    Optional<Category> findByUserAndNameIgnoreCase(AppUser user, String name);

    Optional<Category> findByIdAndUser(Long id, AppUser user);
}
