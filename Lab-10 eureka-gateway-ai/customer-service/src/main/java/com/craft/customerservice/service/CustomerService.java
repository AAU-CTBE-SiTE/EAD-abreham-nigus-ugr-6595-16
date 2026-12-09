package com.craft.customerservice.service;

import com.craft.customerservice.model.Customer;
import com.craft.customerservice.repository.CustomerRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;

    public CustomerService(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    public Customer createCustomer(Customer customer) {
        customer.setId(null); // let MongoDB generate the id
        return customerRepository.save(customer);
    }

    public List<Customer> getAllCustomers() {
        return customerRepository.findAll();
    }

    // Throws 404 Not Found when the customer does not exist.
    // Order Service relies on this 404 to reject orders for unknown customers.
    public Customer getCustomerById(String id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Customer with id " + id + " not found"));
    }

    public Customer updateCustomer(String id, Customer customerDetails) {
        Customer existingCustomer = getCustomerById(id);
        existingCustomer.setName(customerDetails.getName());
        existingCustomer.setEmail(customerDetails.getEmail());
        return customerRepository.save(existingCustomer);
    }

    public void deleteCustomer(String id) {
        Customer existingCustomer = getCustomerById(id);
        customerRepository.delete(existingCustomer);
    }
}
