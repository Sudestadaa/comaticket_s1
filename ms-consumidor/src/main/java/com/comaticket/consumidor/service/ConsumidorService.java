package com.comaticket.consumidor.service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import com.comaticket.consumidor.config.RabbitMQConfig;
import com.comaticket.consumidor.model.BoletaProcesada;
import com.comaticket.consumidor.repository.BoletaProcesadaRepository;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Service
public class ConsumidorService {

    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;
    private final BoletaProcesadaRepository boletaProcesadaRepository;

    public ConsumidorService(RabbitTemplate rabbitTemplate, ObjectMapper objectMapper,
                             BoletaProcesadaRepository boletaProcesadaRepository) {
        this.rabbitTemplate = rabbitTemplate;
        this.objectMapper = objectMapper;
        this.boletaProcesadaRepository = boletaProcesadaRepository;
    }

    public BoletaProcesada consumirYGuardarBoleta() {
        Object mensaje = rabbitTemplate.receiveAndConvert(RabbitMQConfig.QUEUE_TICKETS);

        if (mensaje == null) {
            return null;
        }

        String json = mensaje.toString();
        try {
            JsonNode node = objectMapper.readTree(json);

            if (!node.hasNonNull("id") || !node.hasNonNull("precio")) {
                throw new IllegalArgumentException("Mensaje incompleto en Cola 1: faltan campos obligatorios.");
            }

            BoletaProcesada boleta = BoletaProcesada.builder()
                    .ticketId(node.get("id").asText())
                    .eventoId(node.hasNonNull("eventoId") ? node.get("eventoId").asText() : null)
                    .usuarioId(node.hasNonNull("usuarioId") ? node.get("usuarioId").asText() : null)
                    .nombreCliente(node.hasNonNull("nombreCliente") ? node.get("nombreCliente").asText() : null)
                    .precio(node.get("precio").asDouble())
                    .estado(node.hasNonNull("estado") ? node.get("estado").asText() : "PROCESADO")
                    .s3Url(node.hasNonNull("s3Url") ? node.get("s3Url").asText() : null)
                    .fechaCompra(node.hasNonNull("fechaCreacion")
                            ? LocalDateTime.parse(node.get("fechaCreacion").asText())
                            : LocalDateTime.now())
                    .fechaProcesamientoMQ(LocalDateTime.now())
                    .build();

            return boletaProcesadaRepository.save(boleta);

        } catch (Exception e) {
            enviarAColaDeErrores(json, e.getMessage());
            throw new RuntimeException("Error al procesar mensaje de Cola 1 (enviado a Cola 2): " + e.getMessage(), e);
        }
    }

    private void enviarAColaDeErrores(String payloadOriginal, String motivoError) {
        try {
            Map<String, Object> errorPayload = new HashMap<>();
            errorPayload.put("timestamp", LocalDateTime.now().toString());
            errorPayload.put("origen", "ms-consumidor");
            errorPayload.put("motivoError", motivoError);
            errorPayload.put("payloadOriginal", payloadOriginal);

            String errorJson = objectMapper.writeValueAsString(errorPayload);
            rabbitTemplate.convertAndSend(RabbitMQConfig.QUEUE_ERRORES, errorJson);
        } catch (Exception ex) {
            System.err.println("Error crítico al publicar en Cola 2 desde consumidor: " + ex.getMessage());
        }
    }

    public List<BoletaProcesada> listarBoletasGuardadas() {
        return boletaProcesadaRepository.findAll();
    }
}