
package com.lostloop.returnservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "ms-claim-service")
public interface ClaimClient {

    @GetMapping("/claims/{id}")
    ClaimDTO getClaim(@PathVariable("id") Long id);
}
