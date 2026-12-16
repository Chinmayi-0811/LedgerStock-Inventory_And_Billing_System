package com.chinmayi.inventory.dto;

public record BootstrapStatusResponse(
        boolean adminExists,
        boolean envConfigured
) {
}
