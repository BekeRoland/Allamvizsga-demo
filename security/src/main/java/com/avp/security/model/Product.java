package com.avp.security.model;

import com.avp.security.user.User;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.math.BigInteger;

@Getter
@Setter
@Entity
@Table(
        name = "products",
        uniqueConstraints = @UniqueConstraint(
                columnNames = {"user_id", "name"}
        )
)
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false)
    private String name;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    @JsonIgnore
    private User user;

    @ManyToOne
    @JoinColumn(name = "category_id", nullable = false)
    private ProductCategory category;

    @Column(precision = 12, scale = 2)
    private BigDecimal avgPrice;

    @Column(precision = 12, scale = 2)
    private BigDecimal avgCost;

    private Boolean isActive = true;
}
