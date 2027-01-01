
package com.lostloop.returnservice.controller;

import com.lostloop.returnservice.entity.Return;
import com.lostloop.returnservice.service.ReturnService;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/returns")
public class ReturnController {

    private final ReturnService returnService;

    public ReturnController(ReturnService returnService) {
        this.returnService = returnService;
    }

    // POST /returns
    @PostMapping
    public org.springframework.http.ResponseEntity<Return> createReturn(
            @RequestParam Long claimId,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime slot,
            @RequestParam String pointAccueil,
            @RequestHeader("Idempotency-Key") String requestKey) {

        var created=returnService.createReturn(
                claimId,
                slot,
                pointAccueil,
                requestKey
        );
        return org.springframework.http.ResponseEntity.created(java.net.URI.create("/returns/"+created.getId())).body(created);
    }

    // GET /returns/{id}
    @GetMapping("/{id}")
    public Return getReturn(@PathVariable Long id) {
        return returnService.getReturnById(id);
    }

    // GET /returns?claimId=1
    @GetMapping
    public List<Return> getReturns(
            @RequestParam Long claimId) {

        return returnService.getReturnsByClaim(claimId);
    }

    // PATCH /returns/{id}/complete
    @PatchMapping("/{id}/complete")
    public Return completeReturn(@PathVariable Long id) {
        return returnService.completeReturn(id);
    }
}