package com.avp.security.service;

import com.avp.security.model.Product;
import com.avp.security.repository.ProductRepository;
import com.avp.security.user.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductExportService {

    private final ProductRepository productRepository;

    public byte[] exportProductCsv(User user){
        List<Product> products = productRepository.findByUserAndIsActiveTrue(user);

        StringBuilder sb = new StringBuilder();
        sb.append("name,AvgPrice, AvgCost\n");
        for (Product product : products) {
            sb.append(product.getName())
                    .append(",")
                    .append(product.getAvgPrice())
                    .append(",")
                    .append(product.getAvgCost())
                    .append("\n");
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }
}
