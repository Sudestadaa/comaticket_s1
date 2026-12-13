package com.comaticket.consumidor.model;

import java.time.LocalDateTime;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "boletas_procesadas_s8")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BoletaProcesada {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String ticketId;
    private String eventoId;
    private String usuarioId;
    private String nombreCliente;
    private Double precio;
    private String estado;
    private String s3Url;
    private LocalDateTime fechaCompra;
    private LocalDateTime fechaProcesamientoMQ;
}