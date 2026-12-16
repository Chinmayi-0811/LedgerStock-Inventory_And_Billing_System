package com.chinmayi.inventory.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.List;

public record CreateInvoiceRequest(
        @NotBlank(message = "Customer name is required")
        @Size(max = 150, message = "Customer name must be at most 150 characters")
        String customerName,

        @DecimalMin(value = "0.00", message = "Discount percent cannot be negative")
        @DecimalMax(value = "100.00", message = "Discount percent cannot exceed 100")
        BigDecimal discountPercent,

        @DecimalMin(value = "0.00", message = "Tax percent cannot be negative")
        @DecimalMax(value = "100.00", message = "Tax percent cannot exceed 100")
        BigDecimal taxPercent,

        @NotEmpty(message = "Invoice must contain at least one item")
        @Valid
        List<InvoiceItemRequest> items
) {
}
