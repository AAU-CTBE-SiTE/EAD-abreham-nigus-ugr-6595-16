package com.craft.customerservice.repository;

import com.craft.customerservice.model.Customer;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

// Spring Data MongoDB generates the implementation: save, findAll, findById, delete...
@Repository
public interface CustomerRepository extends MongoRepository<Customer, String> {
}
