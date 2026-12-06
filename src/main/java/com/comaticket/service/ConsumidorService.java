package com.comaticket.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.comaticket.model.ResumenCompra;
import com.comaticket.model.Ticket;
import com.comaticket.repository.ResumenCompraRepository;

import tools.jackson.databind.ObjectMapper;

@Service
public class ConsumidorService {

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ResumenCompraRepository resumenCompraRepository;

    public ResumenCompra consumirYGuardarBoleta() {
        Object mensaje = rabbitTemplate.receiveAndConvert("myQueue");

        if (mensaje == null) {
            return null;
        }

        try {
            String json = mensaje.toString();
            Ticket ticket = objectMapper.readValue(json, Ticket.class);

            ResumenCompra resumen = ResumenCompra.builder()
                    .ticketId(ticket.getId())
                    .eventoId(ticket.getEventoId())
                    .usuarioId(ticket.getUsuarioId())
                    .nombreCliente(ticket.getNombreCliente())
                    .precio(ticket.getPrecio())
                    .estado(ticket.getEstado())
                    .s3Url(ticket.getS3Url())
                    .fechaCompra(ticket.getFechaCreacion())
                    .fechaProcesamientoMQ(LocalDateTime.now())
                    .build();

            ResumenCompra guardado = resumenCompraRepository.save(resumen);
            System.out.println("Boleta consumida de MQ y guardada en resumen_compras: " + guardado.getTicketId());
            return guardado;

        } catch (Exception e) {
            throw new RuntimeException("Error al procesar el mensaje de RabbitMQ: " + e.getMessage(), e);
        }
    }

    public List<ResumenCompra> listarResumenesGuardados() {
        return resumenCompraRepository.findAll();
    }
}