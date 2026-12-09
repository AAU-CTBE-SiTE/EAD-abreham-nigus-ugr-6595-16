package com.craft.aiservice.config;

import com.craft.aiservice.model.CustomerOrder;
import com.craft.aiservice.repository.CustomerOrderRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Runs once at startup: if the ai_db database is empty, it loads the dataset
// (src/main/resources/dataset/customer_orders.csv) into the customer_orders table
@Component
public class DatasetLoader implements CommandLineRunner {

    private static final String DATASET = "dataset/customer_orders.csv";

    private final CustomerOrderRepository customerOrderRepository;

    public DatasetLoader(CustomerOrderRepository customerOrderRepository) {
        this.customerOrderRepository = customerOrderRepository;
    }

    @Override
    public void run(String... args) throws Exception {
        if (customerOrderRepository.count() > 0) {
            return; // already loaded on an earlier start
        }

        List<CustomerOrder> orders = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                new ClassPathResource(DATASET).getInputStream(), StandardCharsets.UTF_8))) {
            reader.readLine(); // skip the header line
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                String[] f = line.split(",");
                orders.add(new CustomerOrder(
                        Long.parseLong(f[0]),
                        Integer.parseInt(f[1]),
                        f[2],
                        f[3],
                        Integer.parseInt(f[4]),
                        Double.parseDouble(f[5]),
                        LocalDate.parse(f[6])));
            }
        }
        customerOrderRepository.saveAll(orders);
        System.out.println("Loaded " + orders.size() + " rows from " + DATASET + " into ai_db");
    }
}
