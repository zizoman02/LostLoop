package com.lostloop.matching.client;

import com.lostloop.matching.dto.DeclarationDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(name = "ms-declaration-service")
public interface DeclarationClient {

    @GetMapping("/declarations/{id}")
    DeclarationDTO getDeclaration(@PathVariable("id") Long id);

    @GetMapping("/declarations")
    List<DeclarationDTO> getDeclarations(
            @RequestParam("type") String type,
            @RequestParam("categorie") String category
    );
}