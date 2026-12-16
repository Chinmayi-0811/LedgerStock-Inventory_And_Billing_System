package com.chinmayi.inventory.service;

import com.chinmayi.inventory.dto.ProductRequest;
import com.chinmayi.inventory.dto.ProductResponse;
import com.chinmayi.inventory.exception.DuplicateResourceException;
import com.chinmayi.inventory.exception.ResourceNotFoundException;
import com.chinmayi.inventory.model.Product;
import com.chinmayi.inventory.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.RoundingMode;
import java.util.List;

/**
 * Manages inventory catalog CRUD and low-stock threshold queries.
 */
@Service
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> getAllProducts(String search, String category) {
        return productRepository.findAllByOrderByNameAsc().stream()
                .filter(p -> category == null || category.isBlank()
                        || p.getCategory().equalsIgnoreCase(category.trim()))
                .filter(p -> {
                    if (search == null || search.isBlank()) {
                        return true;
                    }
                    String q = search.trim().toLowerCase();
                    return p.getName().toLowerCase().contains(q)
                            || p.getSku().toLowerCase().contains(q)
                            || p.getCategory().toLowerCase().contains(q);
                })
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductResponse getProductById(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with ID: " + id));
        return toResponse(product);
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> getLowStockProducts() {
        return productRepository.findLowStockProducts().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public ProductResponse createProduct(ProductRequest request) {
        String sku = request.sku().trim().toUpperCase();
        if (productRepository.existsBySkuIgnoreCase(sku)) {
            throw new DuplicateResourceException("A product with SKU '" + sku + "' already exists.");
        }

        Product product = new Product(
                sku,
                request.name().trim(),
                request.category().trim(),
                request.price().setScale(2, RoundingMode.HALF_UP),
                request.stock(),
                request.lowStockThreshold()
        );
        return toResponse(productRepository.save(product));
    }

    @Transactional
    public ProductResponse updateProduct(Long id, ProductRequest request) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with ID: " + id));

        String sku = request.sku().trim().toUpperCase();
        if (productRepository.existsBySkuIgnoreCaseAndIdNot(sku, id)) {
            throw new DuplicateResourceException("Another product already uses SKU '" + sku + "'.");
        }

        product.setSku(sku);
        product.setName(request.name().trim());
        product.setCategory(request.category().trim());
        product.setPrice(request.price().setScale(2, RoundingMode.HALF_UP));
        product.setStock(request.stock());
        product.setLowStockThreshold(request.lowStockThreshold());

        return toResponse(productRepository.save(product));
    }

    @Transactional
    public void deleteProduct(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with ID: " + id));
        productRepository.delete(product);
    }

    private ProductResponse toResponse(Product p) {
        return new ProductResponse(
                p.getId(),
                p.getSku(),
                p.getName(),
                p.getCategory(),
                p.getPrice(),
                p.getStock(),
                p.getLowStockThreshold(),
                p.getStock() <= p.getLowStockThreshold(),
                p.getVersion(),
                p.getCreatedAt(),
                p.getUpdatedAt()
        );
    }
}
