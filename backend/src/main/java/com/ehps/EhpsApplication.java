package com.ehps;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * EhpsApplication - Entry point for the Enhanced Hybrid Priority Scheduling
 * (EHPS) Intelligent Support Ticket Management System backend.
 *
 * Run with: mvn spring-boot:run
 * API available at: http://localhost:8080
 * WebSocket at:      ws://localhost:8080/ws/queue
 */
@SpringBootApplication
public class EhpsApplication {
    public static void main(String[] args) {
        SpringApplication.run(EhpsApplication.class, args);
    }
}
