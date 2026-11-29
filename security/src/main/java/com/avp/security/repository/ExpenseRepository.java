package com.avp.security.repository;

import com.avp.security.dto.ExpenseSummaryDto;
import com.avp.security.dto.YearlyExpenseSummary;
import com.avp.security.model.Expense;
import com.avp.security.user.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ExpenseRepository extends JpaRepository<Expense, Integer> {
    Optional<Expense> findByUser_IdAndYearAndMonth(Integer userId, Integer year, Integer month);

    boolean existsByUser_IdAndYearAndMonth(Integer userId, Integer year, Integer month);
    List<Expense> findByUserAndYear(
            User user,
            Integer year
    );

    @Query("""
    select new com.avp.security.dto.ExpenseSummaryDto(
        i.year,
        i.month,
        i.amount
    )
    from Expense i
    where i.user = :user
    order by i.year, i.month
""")
    List<ExpenseSummaryDto> findMonthlyExpenseSummary(User user);

    @Query("""
    select new com.avp.security.dto.YearlyExpenseSummary(
        i.year,  
        sum(i.amount)
            )
            from Expense i
            where i.user = :user
            group by i.year
            order by i.year
""")
    List<YearlyExpenseSummary> findYearlyExpenseSummary(User user);
}
