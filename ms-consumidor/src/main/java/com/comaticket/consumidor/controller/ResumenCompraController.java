package com.comaticket.consumidor.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.comaticket.consumidor.model.BoletaProcesada;
import com.comaticket.consumidor.service.ConsumidorService;

@RestController
@RequestMapping("/api/resumen-compras")
@PreAuthorize("hasRole('ADMIN')")
public class ResumenCompraController {

    private final ConsumidorService consumidorService;

    public ResumenCompraController(ConsumidorService consumidorService) {
        this.consumidorService = consumidorService;
    }

    @GetMapping
    public ResponseEntity<List<BoletaProcesada>> obtenerTodas() {
        return ResponseEntity.ok(consumidorService.listarBoletasGuardadas());
    }
}
