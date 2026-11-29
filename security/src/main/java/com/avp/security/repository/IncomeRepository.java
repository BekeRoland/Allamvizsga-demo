package com.avp.security.repository;

import com.avp.security.dto.IncomeSummaryDto;
import com.avp.security.dto.YearlyIncomeSummaryDto;
import com.avp.security.model.Income;
import com.avp.security.user.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface IncomeRepository extends JpaRepository<Income, Integer> {
    Optional<Income> findByUser_IdAndYearAndMonth(Integer userId, Integer year, Integer month);
    List<Income> findByUserAndYear(
            User user,
            Integer year
    );

    @Query("""
    select new com.avp.security.dto.IncomeSummaryDto(
        i.year,
        i.month,
        i.amount
    )
    from Income i
    where i.user = :user
    order by i.year, i.month
""")
List<IncomeSummaryDto> findMonthlyIncomeSummary(User user);


    @Query("""
    select new com.avp.security.dto.YearlyIncomeSummaryDto(
        i.year,  
        sum(i.amount)
            )
            from Income i
            where i.user = :user
            group by i.year
            order by i.year
""")
    List<YearlyIncomeSummaryDto> findYearlyIncomeSummary(User user);
}