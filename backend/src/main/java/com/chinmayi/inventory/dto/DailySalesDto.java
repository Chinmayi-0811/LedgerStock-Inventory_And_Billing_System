package com.chinmayi.inventory.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DailySalesDto(
        LocalDate date,
        long invoiceCount,
        BigDecimal revenue
) {
}
