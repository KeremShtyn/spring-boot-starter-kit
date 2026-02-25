package com.springstarterkit.example.repository;

import com.springstarterkit.example.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProductRepository extends JpaRepository<Product, UUID> {

    Optional<Product> findBySlug(String slug);

    Page<Product> findByCategoryId(UUID categoryId, Pageable pageable);

    Page<Product> findByCreatedBy(String createdBy, Pageable pageable);

    Page<Product> findByActiveTrue(Pageable pageable);

    boolean existsBySku(String sku);
}
