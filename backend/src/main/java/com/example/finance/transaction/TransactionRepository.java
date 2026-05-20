package com.example.finance.transaction;

import com.example.finance.user.AppUser;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    List<Transaction> findAllByUserOrderByDateDesc(AppUser user);

    List<Transaction> findAllByUserAndDateBetweenOrderByDateDesc(AppUser user, LocalDate start, LocalDate end);

    Optional<Transaction> findByIdAndUser(Long id, AppUser user);

    @Query("select t from Transaction t where t.user = :user and lower(t.merchant) like lower(concat('%', :query, '%'))")
    List<Transaction> searchByMerchant(AppUser user, String query);
}
