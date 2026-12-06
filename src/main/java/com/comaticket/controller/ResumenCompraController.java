package com.comaticket.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.comaticket.model.ResumenCompra;
import com.comaticket.service.ConsumidorService;

@RestController
@RequestMapping("/api/resumen-compras")
public class ResumenCompraController {

    private final ConsumidorService consumidorService;

    public ResumenCompraController(ConsumidorService consumidorService) {
        this.consumidorService = consumidorService;
    }

    // Nuevo endpoint que consume la boleta desde RabbitMQ y la guarda en la nueva tabla
    @PostMapping("/consumir")
    public ResponseEntity<?> consumirDesdeCola() {
        ResumenCompra resumenGuardado = consumidorService.consumirYGuardarBoleta();

        if (resumenGuardado == null) {
            return ResponseEntity.ok("No hay boletas pendientes en la cola myQueue.");
        }

        return ResponseEntity.ok(resumenGuardado);
    }

    // Endpoint auxiliar para consultar los registros guardados en la nueva tabla
    @GetMapping
    public ResponseEntity<List<ResumenCompra>> obtenerTodos() {
        return ResponseEntity.ok(consumidorService.listarResumenesGuardados());
    }
}