package com.craft.customerservice.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

// A customer document stored in the "customers" collection in MongoDB
@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "customers")
public class Customer {

    // MongoDB generates this id (an ObjectId such as "6650f1c2a1b2c3d4e5f60718") when it is null
    @Id
    private String id;

    private String name;

    private String email;
}
