package com.lostloop.declaration;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients
public class DeclarationApplication {
    public static void main(String[] args) {
        SpringApplication.run(DeclarationApplication.class, args);
    }
}
