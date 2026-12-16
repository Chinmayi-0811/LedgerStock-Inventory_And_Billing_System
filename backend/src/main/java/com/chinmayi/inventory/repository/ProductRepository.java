package com.chinmayi.inventory.repository;

import com.chinmayi.inventory.model.Product;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {

    List<Product> findAllByOrderByNameAsc();

    Optional<Product> findBySkuIgnoreCase(String sku);

    boolean existsBySkuIgnoreCase(String sku);

    boolean existsBySkuIgnoreCaseAndIdNot(String sku, Long id);

    /**
     * Acquires a database-level PESSIMISTIC_WRITE row lock so concurrent billing
     * transactions cannot oversell the same product stock.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Product p WHERE p.id = :id")
    Optional<Product> findByIdForUpdate(@Param("id") Long id);

    /**
     * Returns products whose current stock is at or below their configured low-stock threshold.
     */
    @Query("SELECT p FROM Product p WHERE p.stock <= p.lowStockThreshold ORDER BY p.stock ASC, p.name ASC")
    List<Product> findLowStockProducts();
}
