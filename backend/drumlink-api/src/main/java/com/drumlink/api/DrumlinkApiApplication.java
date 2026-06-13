package com.drumlink.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "com.drumlink")
public class DrumlinkApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(DrumlinkApiApplication.class, args);
    }
}
