package com.chinmayi.inventory.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record SalesReportResponse(
        LocalDate fromDate,
        LocalDate toDate,
        BigDecimal totalRevenue,
        long totalInvoices,
        long totalItemsSold,
        List<DailySalesDto> dailyTotals,
        List<TopProductSalesDto> topProducts
) {
}
