package com.chinmayi.inventory.service;

import com.chinmayi.inventory.dto.CreateInvoiceRequest;
import com.chinmayi.inventory.dto.InvoiceItemRequest;
import com.chinmayi.inventory.dto.InvoiceResponse;
import com.chinmayi.inventory.exception.BadRequestException;
import com.chinmayi.inventory.exception.InsufficientStockException;
import com.chinmayi.inventory.exception.ResourceNotFoundException;
import com.chinmayi.inventory.model.Invoice;
import com.chinmayi.inventory.model.Product;
import com.chinmayi.inventory.repository.InvoiceRepository;
import com.chinmayi.inventory.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InvoiceServiceTest {

    @Mock
    private InvoiceRepository invoiceRepository;

    @Mock
    private ProductRepository productRepository;

    private InvoiceService invoiceService;

    @BeforeEach
    void setUp() {
        invoiceService = new InvoiceService(invoiceRepository, productRepository);
    }

    @Test
    void createInvoice_locksInSortedIdOrder_mergesDuplicates_andCalculatesTotals() {
        Product p2 = new Product("SKU-002", "Wireless Mouse", "Peripherals", new BigDecimal("25.00"), 10, 3);
        p2.setId(2L);

        Product p5 = new Product("SKU-005", "Mechanical Keyboard", "Peripherals", new BigDecimal("100.00"), 8, 2);
        p5.setId(5L);

        when(productRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(p2));
        when(productRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(p5));
        when(invoiceRepository.existsByInvoiceNumber(anyString())).thenReturn(false);
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(inv -> {
            Invoice saved = inv.getArgument(0);
            saved.setId(101L);
            return saved;
        });

        // Pass product 5 before product 2, and repeat product 2 twice
        CreateInvoiceRequest request = new CreateInvoiceRequest(
                "Acme Retail",
                new BigDecimal("10.00"),
                new BigDecimal("5.00"),
                List.of(
                        new InvoiceItemRequest(5L, 1),
                        new InvoiceItemRequest(2L, 2),
                        new InvoiceItemRequest(2L, 1)
                )
        );

        InvoiceResponse response = invoiceService.createInvoice(request, "cashier1");

        // Verify deadlock-safe ascending lock order: ID 2 before ID 5
        InOrder inOrder = inOrder(productRepository);
        inOrder.verify(productRepository).findByIdForUpdate(2L);
        inOrder.verify(productRepository).findByIdForUpdate(5L);

        // Merged items: 2 lines instead of 3
        assertEquals(2, response.items().size());
        assertEquals(7, p2.getStock()); // 10 - (2 + 1)
        assertEquals(7, p5.getStock()); // 8 - 1

        // Subtotal = 100.00 + (3 * 25.00) = 175.00
        // Discount 10% = 17.50 -> Taxable = 157.50
        // Tax 5% = 7.88 (7.875 HALF_UP) -> Total = 165.38
        assertEquals(new BigDecimal("175.00"), response.subtotal());
        assertEquals(new BigDecimal("17.50"), response.discountAmount());
        assertEquals(new BigDecimal("7.88"), response.taxAmount());
        assertEquals(new BigDecimal("165.38"), response.totalAmount());
        assertTrue(response.invoiceNumber().matches("^INV-\\d{8}-[A-Z0-9]{6}$"));
    }

    @Test
    void createInvoice_throwsInsufficientStock_whenQuantityExceedsAvailable() {
        Product p1 = new Product("SKU-001", "USB-C Hub", "Accessories", new BigDecimal("40.00"), 2, 1);
        p1.setId(1L);

        when(productRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(p1));

        CreateInvoiceRequest request = new CreateInvoiceRequest(
                "Walk-in",
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                List.of(new InvoiceItemRequest(1L, 5))
        );

        assertThrows(InsufficientStockException.class, () -> invoiceService.createInvoice(request, "staff"));
        verify(invoiceRepository, never()).save(any());
        assertEquals(2, p1.getStock());
    }

    @Test
    void createInvoice_throwsNotFound_whenProductMissing() {
        when(productRepository.findByIdForUpdate(99L)).thenReturn(Optional.empty());

        CreateInvoiceRequest request = new CreateInvoiceRequest(
                "Walk-in",
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                List.of(new InvoiceItemRequest(99L, 1))
        );

        assertThrows(ResourceNotFoundException.class, () -> invoiceService.createInvoice(request, "staff"));
        verify(invoiceRepository, never()).save(any());
    }

    @Test
    void createInvoice_throwsBadRequest_whenQuantityBelowOne() {
        CreateInvoiceRequest request = new CreateInvoiceRequest(
                "Walk-in",
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                List.of(new InvoiceItemRequest(1L, 0))
        );

        assertThrows(BadRequestException.class, () -> invoiceService.createInvoice(request, "staff"));
        verify(productRepository, never()).findByIdForUpdate(any());
    }
}
