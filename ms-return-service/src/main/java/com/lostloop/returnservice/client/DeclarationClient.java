
package com.lostloop.returnservice.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "ms-declaration-service")
public interface DeclarationClient {

    @GetMapping("/declarations/{id}")
    DeclarationDTO getDeclaration(@PathVariable("id") Long id);
}
