package com.craft.orderservice.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// The table is called "orders" because ORDER is a reserved word in SQL
@Entity
@Table(name = "orders")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // The id of the customer in Customer Service (MongoDB).
    // Only the id is stored here, never the customer's data.
    private String customerId;

    private String productName;

    private Integer quantity;

    private Double price;
}
