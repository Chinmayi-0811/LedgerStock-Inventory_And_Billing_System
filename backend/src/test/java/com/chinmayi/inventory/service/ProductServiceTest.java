package com.chinmayi.inventory.service;

import com.chinmayi.inventory.dto.ProductRequest;
import com.chinmayi.inventory.dto.ProductResponse;
import com.chinmayi.inventory.exception.DuplicateResourceException;
import com.chinmayi.inventory.exception.ResourceNotFoundException;
import com.chinmayi.inventory.model.Product;
import com.chinmayi.inventory.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    private ProductService productService;

    @BeforeEach
    void setUp() {
        productService = new ProductService(productRepository);
    }

    @Test
    void createProduct_normalizesSkuAndSaves() {
        ProductRequest request = new ProductRequest(
                "sku-101",
                "Thermal Receipt Paper",
                "Supplies",
                new BigDecimal("14.5"),
                25,
                5
        );

        when(productRepository.existsBySkuIgnoreCase("SKU-101")).thenReturn(false);
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> {
            Product saved = inv.getArgument(0);
            saved.setId(1L);
            return saved;
        });

        ProductResponse response = productService.createProduct(request);

        assertEquals("SKU-101", response.sku());
        assertEquals(new BigDecimal("14.50"), response.price());
        assertFalse(response.lowStock());
    }

    @Test
    void createProduct_throwsDuplicateException_whenSkuExists() {
        ProductRequest request = new ProductRequest(
                "SKU-101",
                "Thermal Paper",
                "Supplies",
                new BigDecimal("14.50"),
                10,
                3
        );

        when(productRepository.existsBySkuIgnoreCase("SKU-101")).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> productService.createProduct(request));
        verify(productRepository, never()).save(any());
    }

    @Test
    void getLowStockProducts_returnsFlaggedItems() {
        Product low = new Product("SKU-LOW", "Barcode Scanner", "Hardware", new BigDecimal("85.00"), 2, 5);
        low.setId(10L);
        when(productRepository.findLowStockProducts()).thenReturn(List.of(low));

        List<ProductResponse> results = productService.getLowStockProducts();

        assertEquals(1, results.size());
        assertTrue(results.get(0).lowStock());
    }

    @Test
    void deleteProduct_throwsNotFound_whenMissing() {
        when(productRepository.findById(404L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> productService.deleteProduct(404L));
    }
}
