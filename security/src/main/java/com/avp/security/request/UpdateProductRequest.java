package com.avp.security.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record UpdateProductRequest (
        @NotBlank
        String name,

        @NotNull
        @DecimalMin(value = "0.01", inclusive = true)
        BigDecimal avgPrice,

        @NotNull
        Integer categoryId,

        @NotNull
        @DecimalMin(value = "0.01", inclusive = true)
        BigDecimal avgCost,

        Boolean isActive
){}