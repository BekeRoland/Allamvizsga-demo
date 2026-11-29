package com.avp.security.repository;

import com.avp.security.model.AiInsight;
import com.avp.security.user.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AiInsightRepository extends JpaRepository<AiInsight, Long> {

    Optional<AiInsight> findByUserAndPeriod(User user, String period);

    boolean existsByUserAndPeriod(User user, String period);
}
