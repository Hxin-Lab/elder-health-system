package com.elder.health;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class ElderHealthApplication {
    public static void main(String[] args) {
        SpringApplication.run(ElderHealthApplication.class, args);
    }
}
