package com.montaj.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * API Gateway.
 * The single entry point of Montaj. Clients send all requests to port 8080,
 * and the gateway forwards each request to the right microservice
 * (the routes are defined in config-repo/api-gateway.yml).
 */
@SpringBootApplication
public class ApiGatewayApplication {
    public static void main(String[] args) {
        SpringApplication.run(ApiGatewayApplication.class, args);
    }
}
