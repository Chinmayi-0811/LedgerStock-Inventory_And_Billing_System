package com.chinmayi.inventory.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ProductResponse(
        Long id,
        String sku,
        String name,
        String category,
        BigDecimal price,
        Integer stock,
        Integer lowStockThreshold,
        boolean lowStock,
        Long version,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
