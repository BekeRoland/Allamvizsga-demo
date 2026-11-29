package com.avp.security.controller;

import com.avp.security.model.ProductCategory;
import com.avp.security.request.CreateProductCategoryRequest;
import com.avp.security.service.ProductCategoryService;
import com.avp.security.user.User;
import com.avp.security.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

import java.util.List;

@RestController
@RequestMapping("/api/product-categories")
@RequiredArgsConstructor
public class ProductCategoryController {

    private final ProductCategoryService service;
    private final UserRepository userRepository;

    @PostMapping
    public ResponseEntity<?> create(
            @AuthenticationPrincipal UserDetails principal,
            @Valid @RequestBody CreateProductCategoryRequest request
    ) {
        User user = userRepository
                .findByEmail(principal.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));

        service.create(user.getId(), request.name());
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }


    @GetMapping
    public ResponseEntity<List<ProductCategory>> getAlll(
            @AuthenticationPrincipal UserDetails principal
    ) {
        User user = userRepository
                .findByEmail(principal.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));

        return ResponseEntity.ok(
                service.getAllForUser(user.getId())
        );
    }
}




