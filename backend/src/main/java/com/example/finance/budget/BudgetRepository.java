package com.example.finance.budget;

import com.example.finance.user.AppUser;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BudgetRepository extends JpaRepository<Budget, Long> {
    List<Budget> findAllByUserAndMonthOrderByCategory_Name(AppUser user, String month);

    Optional<Budget> findByIdAndUser(Long id, AppUser user);
}
