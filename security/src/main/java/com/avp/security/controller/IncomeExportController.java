package com.avp.security.controller;

import com.avp.security.service.IncomeExportService;
import com.avp.security.user.User;
import com.avp.security.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/incomes")
@RequiredArgsConstructor
public class IncomeExportController {

    private final UserRepository userRepository;
    private final IncomeExportService incomeExportService;

    @GetMapping(value = "/export", produces = "text/csv")
    public ResponseEntity<byte[]> exportIncomes(
            @AuthenticationPrincipal UserDetails principal,
            @RequestParam Integer year
            ){
        User user = userRepository
                .findByEmail(principal.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));
        byte[] csv = incomeExportService.exportIncomeCsv(user, year);

        String filename = "incomes_" + year + ".csv";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv);
    }


}
