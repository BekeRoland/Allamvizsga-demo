package com.avp.security.controller;

import com.avp.security.dto.IncomeGoalDto;
import com.avp.security.dto.SetIncomeGoalRequest;
import com.avp.security.service.IncomeGoalService;
import com.avp.security.user.User;
import com.avp.security.user.UserRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/income-goals")
@RequiredArgsConstructor
public class IncomeGoalController {

    private final IncomeGoalService incomeGoalService;
    private final UserRepository userRepository;

    /**
     * Éves bevételi cél létrehozása vagy frissítése
     */
    @PostMapping
    public ResponseEntity<?> setGoal(
            @AuthenticationPrincipal UserDetails principal,
            @Valid @RequestBody SetIncomeGoalRequest request
    ) {
        User user = userRepository
                .findByEmail(principal.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));

        incomeGoalService.setYearlyGoal(
                user,
                request.year(),
                request.targetAmount()
        );

        return ResponseEntity.ok().build();
    }


    @GetMapping("/{year}")
    public ResponseEntity<IncomeGoalDto> getGoal(
            @AuthenticationPrincipal UserDetails principal,
            @PathVariable Integer year
    ) {
        User user = userRepository
                .findByEmail(principal.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));

        return ResponseEntity.ok(
                incomeGoalService.getGoal(user, year)
        );
    }
}
