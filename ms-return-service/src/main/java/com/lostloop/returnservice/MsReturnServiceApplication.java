
package com.lostloop.returnservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients
public class MsReturnServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(MsReturnServiceApplication.class, args);
    }
}
