package com.chinmayi.inventory.service;

import com.chinmayi.inventory.dto.CreateInvoiceRequest;
import com.chinmayi.inventory.dto.InvoiceItemRequest;
import com.chinmayi.inventory.dto.InvoiceItemResponse;
import com.chinmayi.inventory.dto.InvoiceResponse;
import com.chinmayi.inventory.exception.BadRequestException;
import com.chinmayi.inventory.exception.InsufficientStockException;
import com.chinmayi.inventory.exception.ResourceNotFoundException;
import com.chinmayi.inventory.model.Invoice;
import com.chinmayi.inventory.model.InvoiceItem;
import com.chinmayi.inventory.model.Product;
import com.chinmayi.inventory.repository.InvoiceRepository;
import com.chinmayi.inventory.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Handles transactional billing, stock locking, BigDecimal invoice math,
 * and invoice history retrieval.
 */
@Service
public class InvoiceService {

    private static final BigDecimal ONE_HUNDRED = BigDecimal.valueOf(100);
    private static final String ALPHANUMERIC = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.BASIC_ISO_DATE;
    private final SecureRandom random = new SecureRandom();

    private final InvoiceRepository invoiceRepository;
    private final ProductRepository productRepository;

    public InvoiceService(InvoiceRepository invoiceRepository, ProductRepository productRepository) {
        this.invoiceRepository = invoiceRepository;
        this.productRepository = productRepository;
    }

    /**
     * Atomically creates an invoice inside a single database transaction:
     * 1. Merges repeated product IDs into single lines and rejects quantities below 1.
     * 2. Acquires PESSIMISTIC_WRITE locks in ascending product ID order to prevent deadlocks.
     * 3. Verifies stock availability and deducts stock.
     * 4. Snapshots product names/unit prices and computes subtotal, discount, tax, and total with BigDecimal.
     * Any runtime exception rolls back all stock deductions and database writes.
     */
    @Transactional
    public InvoiceResponse createInvoice(CreateInvoiceRequest request, String createdByUsername) {
        if (request.items() == null || request.items().isEmpty()) {
            throw new BadRequestException("Invoice must contain at least one item.");
        }

        // Step 1: Merge duplicate product entries into one line while preserving order
        Map<Long, Integer> mergedQuantities = new LinkedHashMap<>();
        for (InvoiceItemRequest itemReq : request.items()) {
            if (itemReq.productId() == null) {
                throw new BadRequestException("Product ID is required for every line item.");
            }
            if (itemReq.quantity() == null || itemReq.quantity() < 1) {
                throw new BadRequestException("Item quantity must be at least 1.");
            }
            mergedQuantities.merge(itemReq.productId(), itemReq.quantity(), Integer::sum);
        }

        // Step 2: Sort product IDs ascending so concurrent transactions always lock rows in the same order
        List<Long> sortedProductIds = mergedQuantities.keySet().stream()
                .sorted()
                .toList();

        Map<Long, Product> lockedProducts = new LinkedHashMap<>();
        for (Long productId : sortedProductIds) {
            Product product = productRepository.findByIdForUpdate(productId)
                    .orElseThrow(() -> new ResourceNotFoundException("Product not found with ID: " + productId));

            int requestedQty = mergedQuantities.get(productId);
            if (product.getStock() < requestedQty) {
                throw new InsufficientStockException(
                        String.format("Insufficient stock for '%s' (SKU %s): available %d, requested %d.",
                                product.getName(), product.getSku(), product.getStock(), requestedQty)
                );
            }

            // Deduct stock within the same transaction
            product.setStock(product.getStock() - requestedQty);
            productRepository.save(product);
            lockedProducts.put(productId, product);
        }

        // Step 3: Build invoice header & line-item snapshots
        Invoice invoice = new Invoice();
        invoice.setInvoiceNumber(generateUniqueInvoiceNumber());
        invoice.setCustomerName(request.customerName().trim());
        invoice.setCreatedByUsername(createdByUsername);

        BigDecimal subtotal = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        for (Map.Entry<Long, Integer> entry : mergedQuantities.entrySet()) {
            Product product = lockedProducts.get(entry.getKey());
            int qty = entry.getValue();

            BigDecimal unitPrice = product.getPrice().setScale(2, RoundingMode.HALF_UP);
            BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(qty))
                    .setScale(2, RoundingMode.HALF_UP);

            InvoiceItem item = new InvoiceItem();
            item.setProductId(product.getId());
            item.setProductSkuSnapshot(product.getSku());
            item.setProductNameSnapshot(product.getName());
            item.setUnitPriceSnapshot(unitPrice);
            item.setQuantity(qty);
            item.setLineTotal(lineTotal);

            invoice.addItem(item);
            subtotal = subtotal.add(lineTotal);
        }

        // Step 4: Calculate discount, tax, and final total using BigDecimal
        BigDecimal discountPercent = normalizePercent(request.discountPercent());
        BigDecimal taxPercent = normalizePercent(request.taxPercent());

        BigDecimal discountAmount = subtotal.multiply(discountPercent)
                .divide(ONE_HUNDRED, 2, RoundingMode.HALF_UP);
        BigDecimal taxableAmount = subtotal.subtract(discountAmount);
        BigDecimal taxAmount = taxableAmount.multiply(taxPercent)
                .divide(ONE_HUNDRED, 2, RoundingMode.HALF_UP);
        BigDecimal totalAmount = taxableAmount.add(taxAmount);

        invoice.setSubtotal(subtotal);
        invoice.setDiscountPercent(discountPercent);
        invoice.setDiscountAmount(discountAmount);
        invoice.setTaxPercent(taxPercent);
        invoice.setTaxAmount(taxAmount);
        invoice.setTotalAmount(totalAmount);

        Invoice saved = invoiceRepository.save(invoice);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<InvoiceResponse> getAllInvoices() {
        return invoiceRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public InvoiceResponse getInvoiceById(Long id) {
        Invoice invoice = findInvoiceEntityById(id);
        return toResponse(invoice);
    }

    @Transactional(readOnly = true)
    public Invoice findInvoiceEntityById(Long id) {
        return invoiceRepository.findByIdWithItems(id)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice not found with ID: " + id));
    }

    private BigDecimal normalizePercent(BigDecimal value) {
        if (value == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        if (value.compareTo(BigDecimal.ZERO) < 0 || value.compareTo(ONE_HUNDRED) > 0) {
            throw new BadRequestException("Percentage values must be between 0 and 100.");
        }
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private String generateUniqueInvoiceNumber() {
        String datePart = LocalDate.now().format(DATE_FMT);
        for (int attempt = 0; attempt < 10; attempt++) {
            StringBuilder suffix = new StringBuilder(6);
            for (int i = 0; i < 6; i++) {
                suffix.append(ALPHANUMERIC.charAt(random.nextInt(ALPHANUMERIC.length())));
            }
            String candidate = "INV-" + datePart + "-" + suffix;
            if (!invoiceRepository.existsByInvoiceNumber(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Unable to generate a unique invoice number.");
    }

    private InvoiceResponse toResponse(Invoice invoice) {
        List<InvoiceItemResponse> itemResponses = invoice.getItems().stream()
                .map(item -> new InvoiceItemResponse(
                        item.getId(),
                        item.getProductId(),
                        item.getProductSkuSnapshot(),
                        item.getProductNameSnapshot(),
                        item.getUnitPriceSnapshot(),
                        item.getQuantity(),
                        item.getLineTotal()
                ))
                .toList();

        return new InvoiceResponse(
                invoice.getId(),
                invoice.getInvoiceNumber(),
                invoice.getCustomerName(),
                invoice.getCreatedByUsername(),
                invoice.getSubtotal(),
                invoice.getDiscountPercent(),
                invoice.getDiscountAmount(),
                invoice.getTaxPercent(),
                invoice.getTaxAmount(),
                invoice.getTotalAmount(),
                invoice.getCreatedAt(),
                itemResponses
        );
    }
}
