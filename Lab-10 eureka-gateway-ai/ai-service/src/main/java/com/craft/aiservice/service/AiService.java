package com.craft.aiservice.service;

import com.craft.aiservice.dto.AskResponse;
import com.craft.aiservice.model.CustomerOrder;
import com.craft.aiservice.repository.CustomerOrderRepository;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Service
public class AiService {

    private static final String INSTRUCTIONS = """
            You are the question-and-answer assistant of an online electronics shop.
            Answer the question using ONLY the shop data below. If the data does not contain
            the answer, say that you do not know. Answer in one to three short sentences.
            Refer to customers as "Customer <id>" followed by their name, for example
            "Customer 102 (Sara Tadesse) has ordered Samsung 29".
            For questions about how many orders a customer has, use the numbers in the
            CUSTOMER SUMMARY section; they are already counted correctly.
            For questions about who ordered a product, use the PRODUCT SUMMARY section
            and list every customer it names.
            """;

    private final ChatClient chatClient;
    private final CustomerOrderRepository customerOrderRepository;

    // ChatClient.Builder is created by Spring AI's Ollama auto-configuration
    // (model and URL come from spring.ai.ollama.* in config-repo/ai-service.yml)
    public AiService(ChatClient.Builder chatClientBuilder, CustomerOrderRepository customerOrderRepository) {
        this.chatClient = chatClientBuilder.build();
        this.customerOrderRepository = customerOrderRepository;
    }

    public AskResponse ask(String question) {
        if (question == null || question.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "question is required");
        }
        String shopData = buildShopData(customerOrderRepository.findAll());

        String answer = chatClient.prompt()
                .system(INSTRUCTIONS + "\n" + shopData)
                .user(question)
                .call()
                .content();

        return new AskResponse(question, answer == null ? "" : answer.trim());
    }

    public List<CustomerOrder> getDataset() {
        return customerOrderRepository.findAll();
    }

    public List<CustomerOrder> getOrdersOfCustomer(Integer customerId) {
        return customerOrderRepository.findByCustomerIdOrderByIdAsc(customerId);
    }

    // Turns the database rows into text the model can read: a per-customer summary
    // (counted here in Java, so the numbers are exact) and the full list of orders
    private String buildShopData(List<CustomerOrder> orders) {
        Map<Integer, List<CustomerOrder>> byCustomer = orders.stream()
                .collect(Collectors.groupingBy(CustomerOrder::getCustomerId, TreeMap::new, Collectors.toList()));

        StringBuilder text = new StringBuilder("CUSTOMER SUMMARY\n");
        byCustomer.forEach((customerId, customerOrders) -> {
            int items = customerOrders.stream().mapToInt(CustomerOrder::getQuantity).sum();
            String products = customerOrders.stream()
                    .map(o -> o.getProductName() + " x" + o.getQuantity())
                    .collect(Collectors.joining(", "));
            text.append("- Customer ").append(customerId)
                    .append(" (").append(customerOrders.get(0).getCustomerName()).append("): ")
                    .append(customerOrders.size()).append(" orders, ")
                    .append(items).append(" items in total. Ordered: ").append(products).append('\n');
        });

        Map<String, List<CustomerOrder>> byProduct = orders.stream()
                .collect(Collectors.groupingBy(CustomerOrder::getProductName, TreeMap::new, Collectors.toList()));

        text.append("\nPRODUCT SUMMARY\n");
        byProduct.forEach((product, productOrders) -> {
            int units = productOrders.stream().mapToInt(CustomerOrder::getQuantity).sum();
            String buyers = productOrders.stream()
                    .map(o -> "Customer " + o.getCustomerId() + " (" + o.getCustomerName() + ") x" + o.getQuantity())
                    .collect(Collectors.joining(", "));
            text.append("- ").append(product).append(": ordered by ")
                    .append(productOrders.size()).append(" customers, ")
                    .append(units).append(" units in total: ").append(buyers).append('\n');
        });

        text.append("\nALL ORDERS (order id | customer id | customer name | product | quantity | unit price in ETB | date)\n");
        for (CustomerOrder o : orders) {
            text.append(o.getId()).append(" | ").append(o.getCustomerId()).append(" | ")
                    .append(o.getCustomerName()).append(" | ").append(o.getProductName()).append(" | ")
                    .append(o.getQuantity()).append(" | ").append(o.getUnitPrice().longValue()).append(" | ")
                    .append(o.getOrderDate()).append('\n');
        }
        return text.toString();
    }
}
