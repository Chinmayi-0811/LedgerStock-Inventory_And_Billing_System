package com.chinmayi.inventory.dto;

import java.math.BigDecimal;

public record TopProductSalesDto(
        Long productId,
        String sku,
        String productName,
        long quantitySold,
        BigDecimal revenue
) {
}
