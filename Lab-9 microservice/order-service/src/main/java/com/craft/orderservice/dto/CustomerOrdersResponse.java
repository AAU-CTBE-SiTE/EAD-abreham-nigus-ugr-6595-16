package com.craft.orderservice.dto;

import com.craft.orderservice.model.Order;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

// One customer and all of their orders (the one-to-many relationship, through customerId)
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CustomerOrdersResponse {
    private CustomerDto customer;
    private int totalOrders;
    private List<Order> orders;
}
