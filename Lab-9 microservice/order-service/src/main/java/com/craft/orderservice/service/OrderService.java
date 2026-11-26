package com.craft.orderservice.service;

import com.craft.orderservice.client.CustomerClient;
import com.craft.orderservice.dto.CustomerDto;
import com.craft.orderservice.dto.CustomerOrdersResponse;
import com.craft.orderservice.dto.OrderResponse;
import com.craft.orderservice.model.Order;
import com.craft.orderservice.repository.OrderRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final CustomerClient customerClient;

    public OrderService(OrderRepository orderRepository, CustomerClient customerClient) {
        this.orderRepository = orderRepository;
        this.customerClient = customerClient;
    }

    // Saves the order only if Customer Service confirms the customer exists
    public OrderResponse createOrder(Order order) {
        CustomerDto customer = findExistingCustomer(order.getCustomerId());
        order.setId(null); // let MySQL generate the id
        Order savedOrder = orderRepository.save(order);
        return toResponse(savedOrder, customer);
    }

    public List<Order> getAllOrders() {
        return orderRepository.findAll();
    }

    // The order plus the customer who placed it (fetched from Customer Service)
    public OrderResponse getOrderById(Long id) {
        Order order = findOrder(id);
        CustomerDto customer = customerClient.getCustomerById(order.getCustomerId());
        return toResponse(order, customer);
    }

    public OrderResponse updateOrder(Long id, Order orderDetails) {
        Order existingOrder = findOrder(id);
        CustomerDto customer = findExistingCustomer(orderDetails.getCustomerId());
        existingOrder.setCustomerId(orderDetails.getCustomerId());
        existingOrder.setProductName(orderDetails.getProductName());
        existingOrder.setQuantity(orderDetails.getQuantity());
        existingOrder.setPrice(orderDetails.getPrice());
        Order savedOrder = orderRepository.save(existingOrder);
        return toResponse(savedOrder, customer);
    }

    public void deleteOrder(Long id) {
        Order existingOrder = findOrder(id);
        orderRepository.delete(existingOrder);
    }

    // One customer -> many orders, linked only by customerId
    public CustomerOrdersResponse getOrdersByCustomer(String customerId) {
        CustomerDto customer = customerClient.getCustomerById(customerId);
        if (customer == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "Customer with id " + customerId + " not found");
        }
        List<Order> orders = orderRepository.findByCustomerId(customerId);
        return new CustomerOrdersResponse(customer, orders.size(), orders);
    }

    private Order findOrder(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Order with id " + id + " not found"));
    }

    // Asks Customer Service whether the customer exists; rejects the request if not
    private CustomerDto findExistingCustomer(String customerId) {
        if (customerId == null || customerId.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "customerId is required");
        }
        CustomerDto customer = customerClient.getCustomerById(customerId);
        if (customer == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Customer with id " + customerId + " does not exist, order rejected");
        }
        return customer;
    }

    private OrderResponse toResponse(Order order, CustomerDto customer) {
        return new OrderResponse(order.getId(), order.getProductName(),
                order.getQuantity(), order.getPrice(), customer);
    }
}
