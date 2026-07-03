package com.agrimanage;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class AgriManageApplication {

    public static void main(String[] args) {
        SpringApplication.run(AgriManageApplication.class, args);
    }
}
