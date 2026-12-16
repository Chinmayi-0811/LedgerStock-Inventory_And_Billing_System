package com.chinmayi.inventory.repository;

import com.chinmayi.inventory.model.Invoice;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {

    @EntityGraph(attributePaths = "items")
    List<Invoice> findAllByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = "items")
    @Query("SELECT i FROM Invoice i WHERE i.id = :id")
    Optional<Invoice> findByIdWithItems(@Param("id") Long id);

    @EntityGraph(attributePaths = "items")
    List<Invoice> findByCreatedAtBetweenOrderByCreatedAtAsc(LocalDateTime start, LocalDateTime end);

    boolean existsByInvoiceNumber(String invoiceNumber);
}
