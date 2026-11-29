package com.avp.security.model;

import com.avp.security.user.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(
        name = "income_goals",
        uniqueConstraints = @UniqueConstraint(
                columnNames = {"user_id", "year"}
        )
)
@Getter
@Setter
public class IncomeGoal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    private Integer year;

    private BigDecimal targetAmount;
}


