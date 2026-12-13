package com.comaticket.productor.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.comaticket.productor.dto.TicketMessageDTO;
import com.comaticket.productor.service.ProductorService;

@RestController
@RequestMapping("/api/productor")
@PreAuthorize("hasRole('ADMIN')")
public class ProductorController {

    private final ProductorService productorService;

    public ProductorController(ProductorService productorService) {
        this.productorService = productorService;
    }

    @PostMapping("/enviar")
    public ResponseEntity<String> enviarTicket(@RequestBody TicketMessageDTO ticket) {
        String resultado = productorService.procesarYEnviarTicket(ticket);
        return ResponseEntity.ok(resultado);
    }
}