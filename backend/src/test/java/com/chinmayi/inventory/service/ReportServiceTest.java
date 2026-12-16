package com.chinmayi.inventory.service;

import com.chinmayi.inventory.dto.SalesReportResponse;
import com.chinmayi.inventory.exception.BadRequestException;
import com.chinmayi.inventory.model.Invoice;
import com.chinmayi.inventory.model.InvoiceItem;
import com.chinmayi.inventory.repository.InvoiceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    @Mock
    private InvoiceRepository invoiceRepository;

    private ReportService reportService;

    @BeforeEach
    void setUp() {
        reportService = new ReportService(invoiceRepository);
    }

    @Test
    void getSalesReport_aggregatesDailyTotalsAndTopProducts() {
        Invoice inv = new Invoice();
        inv.setId(1L);
        inv.setInvoiceNumber("INV-20261215-ABC123");
        inv.setCustomerName("Cafe North");
        inv.setTotalAmount(new BigDecimal("150.00"));
        inv.setCreatedAt(LocalDateTime.of(2026, 12, 15, 10, 30));

        InvoiceItem item = new InvoiceItem();
        item.setProductId(10L);
        item.setProductSkuSnapshot("SKU-COF");
        item.setProductNameSnapshot("Espresso Beans 1kg");
        item.setUnitPriceSnapshot(new BigDecimal("50.00"));
        item.setQuantity(3);
        item.setLineTotal(new BigDecimal("150.00"));
        inv.addItem(item);

        when(invoiceRepository.findByCreatedAtBetweenOrderByCreatedAtAsc(any(), any()))
                .thenReturn(List.of(inv));

        SalesReportResponse report = reportService.getSalesReport(
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 15)
        );

        assertEquals(new BigDecimal("150.00"), report.totalRevenue());
        assertEquals(1L, report.totalInvoices());
        assertEquals(3L, report.totalItemsSold());
        assertEquals(1, report.dailyTotals().size());
        assertEquals(1, report.topProducts().size());
        assertEquals("Espresso Beans 1kg", report.topProducts().get(0).productName());
    }

    @Test
    void getSalesReport_throwsBadRequest_whenFromAfterTo() {
        assertThrows(BadRequestException.class, () ->
                reportService.getSalesReport(LocalDate.of(2026, 12, 20), LocalDate.of(2026, 12, 10)));
    }
}
