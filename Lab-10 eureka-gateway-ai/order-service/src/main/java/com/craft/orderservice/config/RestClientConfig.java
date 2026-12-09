package com.craft.orderservice.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfig {

    // A plain builder for everything else, e.g. the Eureka client's own calls to
    // http://localhost:8761. Without it, Eureka would use the load-balanced builder
    // and try to look up "localhost" as a service name.
    @Bean
    @Primary
    public RestClient.Builder restClientBuilder() {
        return RestClient.builder();
    }

    // @LoadBalanced: a RestClient built from this builder understands service names.
    // A URL like http://customer-service/... is looked up in Eureka and sent to a
    // running instance of Customer Service, so we never hard-code its host and port.
    @Bean
    @LoadBalanced
    public RestClient.Builder loadBalancedRestClientBuilder() {
        return RestClient.builder();
    }

    // The RestClient Order Service uses to call Customer Service.
    // customer-service.base-url comes from the Config Server: http://customer-service
    @Bean
    public RestClient customerRestClient(@Value("${customer-service.base-url}") String customerServiceUrl) {
        return loadBalancedRestClientBuilder()
                .baseUrl(customerServiceUrl)
                .build();
    }
}
