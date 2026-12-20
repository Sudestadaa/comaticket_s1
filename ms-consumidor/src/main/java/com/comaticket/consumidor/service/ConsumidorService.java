package com.comaticket.consumidor.service;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Service;

import com.comaticket.consumidor.config.RabbitMQConfig;
import com.comaticket.consumidor.model.BoletaProcesada;
import com.comaticket.consumidor.repository.BoletaProcesadaRepository;
import com.rabbitmq.client.Channel;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Service
public class ConsumidorService {

    private final ObjectMapper objectMapper;
    private final BoletaProcesadaRepository boletaProcesadaRepository;

    public ConsumidorService(ObjectMapper objectMapper,
                             BoletaProcesadaRepository boletaProcesadaRepository) {
        this.objectMapper = objectMapper;
        this.boletaProcesadaRepository = boletaProcesadaRepository;
    }

    @RabbitListener(queues = RabbitMQConfig.QUEUE_TICKETS)
    public void recibirYProcesarBoleta(String json,
                                       Channel channel,
                                       @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        try {
            JsonNode node = objectMapper.readTree(json);

            if (!node.hasNonNull("id") || node.get("id").asText().isBlank()
                    || !node.hasNonNull("precio") || node.get("precio").asDouble() <= 0
                    || !node.hasNonNull("eventoId") || node.get("eventoId").asText().isBlank()) {
                throw new IllegalArgumentException("Mensaje inválido en Cola 1: faltan campos obligatorios o precio <= 0.");
            }

            BoletaProcesada boleta = BoletaProcesada.builder()
                    .ticketId(node.get("id").asText())
                    .eventoId(node.get("eventoId").asText())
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

            boletaProcesadaRepository.save(boleta);

            // Confirmar procesamiento exitoso
            channel.basicAck(deliveryTag, false);

        } catch (Exception e) {
            System.err.println("Error al procesar mensaje de Cola 1. Enviando NACK (requeue=false) -> " + e.getMessage());
            // Rechazar sin reencolar: RabbitMQ lo deriva automáticamente a tickets.error.queue vía DLX
            channel.basicNack(deliveryTag, false, false);
        }
    }

    public List<BoletaProcesada> listarBoletasGuardadas() {
        return boletaProcesadaRepository.findAll();
    }
}
