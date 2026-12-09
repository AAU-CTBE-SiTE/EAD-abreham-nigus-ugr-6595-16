package com.craft.orderservice.repository;

import com.craft.orderservice.model.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    // Derived query: SELECT * FROM orders WHERE customer_id = ?
    List<Order> findByCustomerId(String customerId);
}
