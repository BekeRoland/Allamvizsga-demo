package com.avp.security.controller;

import com.avp.security.model.Product;
import com.avp.security.repository.ProductCategoryRepository;
import com.avp.security.repository.ProductRepository;
import com.avp.security.request.CreateProductRequest;
import com.avp.security.request.UpdateProductRequest;
import com.avp.security.service.ProductService;
import com.avp.security.user.User;
import com.avp.security.user.UserRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;

    @PostMapping
    public ResponseEntity<?> createOrUpdateProduct(
            @AuthenticationPrincipal UserDetails principal,
            @Valid @RequestBody CreateProductRequest request
    ) {
        User user = userRepository
                .findByEmail(principal.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));

        productService.createProduct(
                user.getId(),
                request.name(),
                request.categoryId(),
                request.avgPrice(),
                request.avgCost()
        );
        return ResponseEntity.ok().build();
    }

    @PatchMapping("/{id}")
    public ResponseEntity<Void>updateProduct(
            @AuthenticationPrincipal UserDetails principlal,
            @PathVariable Integer id,
            @Valid @RequestBody UpdateProductRequest request
    ){
        User user = userRepository
                .findByEmail(principlal.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));

        productService.updateProduct(
                user.getId(),
                id,
                request.name(),
                request.categoryId(),
                request.avgPrice(),
                request.avgCost(),
                request.isActive()
        );
        return ResponseEntity.ok().build();
    }

    @GetMapping
    public List<Product> getAll(
            @AuthenticationPrincipal UserDetails principal
    ) {
        User user = userRepository
                .findByEmail(principal.getUsername())
                .orElseThrow();

        return productRepository.findByUserAndIsActiveTrue(user);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProduct(
            @AuthenticationPrincipal UserDetails principal,
            @PathVariable Integer id
    ){
        User user = userRepository
                .findByEmail(principal.getUsername())
                .orElseThrow();

        productService.deactivateProduct(user.getId(), id);
        return ResponseEntity.noContent().build();
    }
}

