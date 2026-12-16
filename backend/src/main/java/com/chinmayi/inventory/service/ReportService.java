package com.chinmayi.inventory.service;

import com.chinmayi.inventory.dto.DailySalesDto;
import com.chinmayi.inventory.dto.SalesReportResponse;
import com.chinmayi.inventory.dto.TopProductSalesDto;
import com.chinmayi.inventory.exception.BadRequestException;
import com.chinmayi.inventory.model.Invoice;
import com.chinmayi.inventory.model.InvoiceItem;
import com.chinmayi.inventory.repository.InvoiceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

/**
 * Generates daily revenue totals and top-selling product rankings over a date range.
 */
@Service
public class ReportService {

    private final InvoiceRepository invoiceRepository;

    public ReportService(InvoiceRepository invoiceRepository) {
        this.invoiceRepository = invoiceRepository;
    }

    @Transactional(readOnly = true)
    public SalesReportResponse getSalesReport(LocalDate from, LocalDate to) {
        LocalDate effectiveTo = (to != null) ? to : LocalDate.now();
        LocalDate effectiveFrom = (from != null) ? from : effectiveTo.minusDays(29);

        if (effectiveFrom.isAfter(effectiveTo)) {
            throw new BadRequestException("'from' date must not be after 'to' date.");
        }

        LocalDateTime start = effectiveFrom.atStartOfDay();
        LocalDateTime end = effectiveTo.atTime(LocalTime.MAX);

        List<Invoice> invoices = invoiceRepository.findByCreatedAtBetweenOrderByCreatedAtAsc(start, end);

        BigDecimal totalRevenue = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        long totalItemsSold = 0L;

        Map<LocalDate, DailyAccumulator> dailyMap = new TreeMap<>();
        Map<String, ProductAccumulator> productMap = new HashMap<>();

        for (Invoice invoice : invoices) {
            LocalDate day = invoice.getCreatedAt().toLocalDate();
            DailyAccumulator daily = dailyMap.computeIfAbsent(day, d -> new DailyAccumulator());
            daily.invoiceCount++;
            daily.revenue = daily.revenue.add(invoice.getTotalAmount());

            totalRevenue = totalRevenue.add(invoice.getTotalAmount());

            for (InvoiceItem item : invoice.getItems()) {
                totalItemsSold += item.getQuantity();
                String key = item.getProductId() + "::" + item.getProductSkuSnapshot();
                ProductAccumulator acc = productMap.computeIfAbsent(
                        key,
                        k -> new ProductAccumulator(
                                item.getProductId(),
                                item.getProductSkuSnapshot(),
                                item.getProductNameSnapshot()
                        )
                );
                acc.quantitySold += item.getQuantity();
                acc.revenue = acc.revenue.add(item.getLineTotal());
            }
        }

        List<DailySalesDto> dailyTotals = dailyMap.entrySet().stream()
                .map(e -> new DailySalesDto(
                        e.getKey(),
                        e.getValue().invoiceCount,
                        e.getValue().revenue.setScale(2, RoundingMode.HALF_UP)
                ))
                .toList();

        List<TopProductSalesDto> topProducts = productMap.values().stream()
                .sorted(Comparator.comparing((ProductAccumulator p) -> p.revenue).reversed()
                        .thenComparing(Comparator.comparingLong((ProductAccumulator p) -> p.quantitySold).reversed()))
                .limit(10)
                .map(p -> new TopProductSalesDto(
                        p.productId,
                        p.sku,
                        p.productName,
                        p.quantitySold,
                        p.revenue.setScale(2, RoundingMode.HALF_UP)
                ))
                .toList();

        return new SalesReportResponse(
                effectiveFrom,
                effectiveTo,
                totalRevenue,
                invoices.size(),
                totalItemsSold,
                dailyTotals,
                topProducts
        );
    }

    private static class DailyAccumulator {
        long invoiceCount = 0L;
        BigDecimal revenue = BigDecimal.ZERO;
    }

    private static class ProductAccumulator {
        final Long productId;
        final String sku;
        final String productName;
        long quantitySold = 0L;
        BigDecimal revenue = BigDecimal.ZERO;

        ProductAccumulator(Long productId, String sku, String productName) {
            this.productId = productId;
            this.sku = sku;
            this.productName = productName;
        }
    }
}
