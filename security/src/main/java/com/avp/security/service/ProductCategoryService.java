package com.avp.security.service;

import com.avp.security.model.ProductCategory;
import com.avp.security.repository.ProductCategoryRepository;
import com.avp.security.repository.ProductRepository;
import com.avp.security.user.User;
import com.avp.security.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductCategoryService {

    private final ProductCategoryRepository productCategoryRepository;
    private final UserRepository userRepository;

    public ProductCategory create(Integer userId, String name) {
        User user = userRepository.getReferenceById(userId);
        String normalizedName = name == null ? null : name.trim();

        if (normalizedName == null || normalizedName.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Name is required");
        }

        if (productCategoryRepository.existsByUserAndNameIgnoreCase(user, normalizedName)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Category already exists");
        }

        try {
            ProductCategory c = new ProductCategory();
            c.setUser(user);
            c.setName(normalizedName);
            c.setIsActive(true);
            return productCategoryRepository.save(c);
        } catch (org.springframework.dao.DataIntegrityViolationException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Category already exists", ex);
        }
    }

    public List<ProductCategory> getAllForUser(Integer userId) {
        User user = userRepository.getReferenceById(userId);
        return productCategoryRepository.findByUserAndIsActiveTrue(user);
    }
}
