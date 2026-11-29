package com.avp.security.service;

import com.avp.security.model.Product;
import com.avp.security.model.ProductCategory;
import com.avp.security.repository.ProductCategoryRepository;
import com.avp.security.repository.ProductRepository;
import com.avp.security.user.User;
import com.avp.security.user.UserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final ProductCategoryRepository productCategoryRepository;
    private final UserRepository userRepository;




    @Transactional
    public Product createProduct(
            Integer userId,
            String name,
            Integer categoryId,
            BigDecimal avgPrice,
            BigDecimal avgCost
    ) {
        User user = userRepository.getReferenceById(userId);
        ProductCategory category =
                productCategoryRepository.getReferenceById(categoryId);

        return productRepository
                .findByUserAndName(user, name)
                .map(existing -> {
                    if (existing.getIsActive()) {
                        throw new RuntimeException("Már létezik ilyen nevű termék");
                    }

                    existing.setCategory(category);
                    existing.setAvgPrice(avgPrice);
                    existing.setAvgCost(avgCost);
                    existing.setIsActive(true);

                    return existing;
                })
                .orElseGet(() -> {
                    // ➕ teljesen új termék
                    Product p = new Product();
                    p.setUser(user);
                    p.setName(name);
                    p.setCategory(category);
                    p.setAvgPrice(avgPrice);
                    p.setAvgCost(avgCost);
                    p.setIsActive(true);
                    return productRepository.save(p);
                });
    }


    @Transactional
    public Product updateProduct(
            Integer userId,
            Integer productId,
            String name,
            Integer categoryId,
            BigDecimal avgPrice,
            BigDecimal avgCost,
            Boolean isActive
    ) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new RuntimeException("Product not found"));

        if (!product.getUser().getId().equals(userId)) {
            throw new RuntimeException("Access denied");
        }

        ProductCategory category = productCategoryRepository.getReferenceById(categoryId);

        product.setName(name);
        product.setCategory(category);
        product.setAvgPrice(avgPrice);
        product.setAvgCost(avgCost);
        product.setIsActive(isActive);

        return product;
    }

   /* @Transactional
    public Product addOrUpdateProduct(
            Integer userId,
            String name,
            Integer categoryId,
            BigDecimal avgPrice,
            BigDecimal avgCost,
            Boolean isActive
    ) {

        User user = userRepository.getReferenceById(userId);
        ProductCategory category =
                productCategoryRepository.getReferenceById(categoryId);

        return productRepository
                .findByUserAndName(user, name)
                .map(existing -> {
                    existing.setAvgPrice(avgPrice);
                    existing.setAvgCost(avgCost);
                    existing.setIsActive(isActive);
                    existing.setCategory(category);
                    return existing;
                })
                .orElseGet(() -> {
                    Product p = new Product();
                    p.setUser(user);
                    p.setName(name);
                    p.setCategory(category);
                    p.setAvgPrice(avgPrice);
                    p.setAvgCost(avgCost);
                    p.setIsActive(isActive);
                    return productRepository.save(p);
                });
    }
    */

    @Transactional
    public void deactivateProduct(Integer userId, Integer productId) {
        Product product = productRepository
                .findById(productId)
                .orElseThrow(() -> new RuntimeException("Product not found"));
        if(!product.getUser().getId().equals(userId)){
            throw new RuntimeException("Unauthorized");
        }
        product.setIsActive(false);
    }
}
