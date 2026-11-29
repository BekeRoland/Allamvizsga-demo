package com.avp.security.repository;

import com.avp.security.model.IncomeGoal;
import com.avp.security.user.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface IncomeGoalRepository extends JpaRepository<IncomeGoal, Integer> {

    Optional<IncomeGoal> findByUserAndYear(User user, Integer year);

}
