package com.avp.security.service;

import com.avp.security.dto.MonthlyBusinessSummary;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
public class RuleService {

    public List<String> evaluate(MonthlyBusinessSummary summary) {

        List<String> flags = new ArrayList<>();

        if (summary.profitMargin()
                .compareTo(BigDecimal.valueOf(10)) < 0) {
            flags.add("LOW_MARGIN");
        }

        if (summary.profit()
                .compareTo(BigDecimal.ZERO) < 0) {
            flags.add("LOSS");
        }

        if (summary.expenseChangePct()
                .compareTo(BigDecimal.valueOf(15)) > 0) {
            flags.add("EXPENSE_SPIKE");
        }

        if (summary.profitChangePct()
                .compareTo(BigDecimal.valueOf(-10)) < 0) {
            flags.add("DECLINING_PROFIT");
        }

        return flags;
    }
}
