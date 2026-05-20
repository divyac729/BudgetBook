package com.example.finance.recurring;

import com.example.finance.user.AppUser;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RecurringExpenseRepository extends JpaRepository<RecurringExpense, Long> {
    List<RecurringExpense> findAllByUserOrderByNextDueDate(AppUser user);

    Optional<RecurringExpense> findByIdAndUser(Long id, AppUser user);
}
