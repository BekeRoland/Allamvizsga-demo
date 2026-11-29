package com.avp.security.repository;

import com.avp.security.model.Product;
import com.avp.security.user.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Integer> {

    List<Product> findByUserAndIsActiveTrue(User user);

    Optional<Product> findByUserAndName(User user, String name);

    User user_id(Integer userId);

    boolean existsByUserAndName(User user, String name);
}
