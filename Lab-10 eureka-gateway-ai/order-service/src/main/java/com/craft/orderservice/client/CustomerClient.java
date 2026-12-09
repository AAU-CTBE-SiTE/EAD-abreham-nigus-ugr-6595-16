package com.craft.orderservice.client;

import com.craft.orderservice.dto.CustomerDto;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

// Calls Customer Service over HTTP using the load-balanced RestClient from RestClientConfig
@Component
public class CustomerClient {

    private final RestClient customerRestClient;

    public CustomerClient(RestClient customerRestClient) {
        this.customerRestClient = customerRestClient;
    }

    // GET http://customer-service/api/customers/{id} (resolved through Eureka)
    // Returns the customer, or null when Customer Service answers 404 Not Found.
    public CustomerDto getCustomerById(String customerId) {
        try {
            return customerRestClient.get()
                    .uri("/api/customers/{id}", customerId)
                    .retrieve()
                    .body(CustomerDto.class);
        } catch (HttpClientErrorException.NotFound e) {
            return null;
        } catch (RestClientException | IllegalStateException e) {
            // Customer Service is stopped, unreachable or not registered in Eureka
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Customer Service is not available, try again later");
        }
    }
}
