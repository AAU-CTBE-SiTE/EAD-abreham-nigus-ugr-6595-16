package com.craft.orderservice.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// The customer JSON received from Customer Service: {"id": "...", "name": "...", "email": "..."}
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CustomerDto {
    private String id;
    private String name;
    private String email;
}
