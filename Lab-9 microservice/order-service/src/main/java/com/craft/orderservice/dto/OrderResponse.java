package com.craft.orderservice.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// One order together with the customer who placed it.
// Built in OrderService; the Order entity in MySQL is not changed.
@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderResponse {
    private Long orderId;
    private String productName;
    private Integer quantity;
    private Double price;
    private CustomerDto customer;
}
