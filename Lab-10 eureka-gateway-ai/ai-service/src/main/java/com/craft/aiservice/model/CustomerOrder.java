package com.craft.aiservice.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

// One row of the AI service's dataset: which customer ordered which product.
// The ids come from the dataset file, so they are not generated.
@Entity
@Table(name = "customer_orders")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CustomerOrder {

    @Id
    private Long id;

    private Integer customerId;

    private String customerName;

    private String productName;

    private Integer quantity;

    private Double unitPrice;

    private LocalDate orderDate;
}
