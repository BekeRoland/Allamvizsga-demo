package com.avp.security.repository;

import com.avp.security.model.ProductCategory;
import com.avp.security.user.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProductCategoryRepository extends JpaRepository<ProductCategory, Integer> {

    List<ProductCategory> findByUserAndIsActiveTrue(User user);

    boolean existsByUserAndNameIgnoreCase(User user, String name);

}
