package com.montaj.stage;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Stage Service: manages the stages of each order, their approval and revision rounds (F5, F7). */
@SpringBootApplication
public class StageServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(StageServiceApplication.class, args);
    }
}
