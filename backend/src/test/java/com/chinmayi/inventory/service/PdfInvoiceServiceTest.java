package com.chinmayi.inventory.service;

import com.chinmayi.inventory.config.ShopProperties;
import com.chinmayi.inventory.model.Invoice;
import com.chinmayi.inventory.model.InvoiceItem;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class PdfInvoiceServiceTest {

    @Test
    void generateInvoicePdf_producesValidPdfDocument() {
        ShopProperties props = new ShopProperties();
        props.setName("LedgerStock Test Store");
        props.setAddress("100 Main St");
        props.setPhone("+1 555 0100");

        PdfInvoiceService pdfService = new PdfInvoiceService(props);

        Invoice invoice = new Invoice();
        invoice.setInvoiceNumber("INV-20261215-TEST01");
        invoice.setCustomerName("BrightBooks Co.");
        invoice.setCreatedByUsername("admin");
        invoice.setCreatedAt(LocalDateTime.of(2026, 12, 15, 11, 15));
        invoice.setSubtotal(new BigDecimal("200.00"));
        invoice.setDiscountPercent(new BigDecimal("10.00"));
        invoice.setDiscountAmount(new BigDecimal("20.00"));
        invoice.setTaxPercent(new BigDecimal("8.00"));
        invoice.setTaxAmount(new BigDecimal("14.40"));
        invoice.setTotalAmount(new BigDecimal("194.40"));

        InvoiceItem item = new InvoiceItem();
        item.setProductId(1L);
        item.setProductSkuSnapshot("SKU-001");
        item.setProductNameSnapshot("Laser Printer Toner");
        item.setUnitPriceSnapshot(new BigDecimal("100.00"));
        item.setQuantity(2);
        item.setLineTotal(new BigDecimal("200.00"));
        invoice.addItem(item);

        byte[] pdfBytes = pdfService.generateInvoicePdf(invoice);

        assertNotNull(pdfBytes);
        assertTrue(pdfBytes.length > 500);
        String header = new String(pdfBytes, 0, 5, StandardCharsets.US_ASCII);
        assertEquals("%PDF-", header);
    }
}
