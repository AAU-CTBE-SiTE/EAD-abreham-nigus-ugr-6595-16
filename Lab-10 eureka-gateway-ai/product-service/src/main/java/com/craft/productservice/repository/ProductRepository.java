package com.craft.productservice.repository;

import com.craft.productservice.model.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    // Derived query: SELECT * FROM products WHERE LOWER(brand) = LOWER(?)
    List<Product> findByBrandIgnoreCase(String brand);
}
