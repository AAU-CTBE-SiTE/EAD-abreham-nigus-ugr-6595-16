package com.craft.orderservice.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfig {

    // One RestClient bean, pointing at Customer Service (http://localhost:8081).
    // Spring injects it wherever a RestClient is needed (CustomerClient).
    @Bean
    public RestClient customerRestClient(@Value("${customer-service.base-url}") String customerServiceUrl) {
        return RestClient.builder()
                .baseUrl(customerServiceUrl)
                .build();
    }
}
