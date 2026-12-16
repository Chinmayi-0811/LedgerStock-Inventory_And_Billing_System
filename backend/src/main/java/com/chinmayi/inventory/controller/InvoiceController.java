package com.chinmayi.inventory.controller;

import com.chinmayi.inventory.dto.CreateInvoiceRequest;
import com.chinmayi.inventory.dto.InvoiceResponse;
import com.chinmayi.inventory.model.Invoice;
import com.chinmayi.inventory.service.InvoiceService;
import com.chinmayi.inventory.service.PdfInvoiceService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST endpoints for billing, invoice history, and OpenPDF downloads.
 */
@RestController
@RequestMapping("/api/invoices")
public class InvoiceController {

    private final InvoiceService invoiceService;
    private final PdfInvoiceService pdfInvoiceService;

    public InvoiceController(InvoiceService invoiceService, PdfInvoiceService pdfInvoiceService) {
        this.invoiceService = invoiceService;
        this.pdfInvoiceService = pdfInvoiceService;
    }

    @PostMapping
    public ResponseEntity<InvoiceResponse> createInvoice(
            @Valid @RequestBody CreateInvoiceRequest request,
            Authentication authentication
    ) {
        InvoiceResponse created = invoiceService.createInvoice(request, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    public ResponseEntity<List<InvoiceResponse>> getAllInvoices() {
        return ResponseEntity.ok(invoiceService.getAllInvoices());
    }

    @GetMapping("/{id}")
    public ResponseEntity<InvoiceResponse> getInvoiceById(@PathVariable("id") Long id) {
        return ResponseEntity.ok(invoiceService.getInvoiceById(id));
    }

    @GetMapping("/{id}/pdf")
    public ResponseEntity<byte[]> downloadInvoicePdf(@PathVariable("id") Long id) {
        Invoice invoice = invoiceService.findInvoiceEntityById(id);
        byte[] pdfBytes = pdfInvoiceService.generateInvoicePdf(invoice);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + invoice.getInvoiceNumber() + ".pdf\"")
                .body(pdfBytes);
    }
}
