package com.lostloop.matching;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients
public class MsMatchingServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(MsMatchingServiceApplication.class, args);
    }
}
