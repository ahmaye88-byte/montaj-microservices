package com.montaj.montage;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * AI Montage Service: the montage templates and the AI edit jobs of Montaj.
 * Bounded context "AI-assisted editing" - owns two aggregates: Template and EditJob.
 */
@SpringBootApplication
public class AiMontageServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(AiMontageServiceApplication.class, args);
    }
}
