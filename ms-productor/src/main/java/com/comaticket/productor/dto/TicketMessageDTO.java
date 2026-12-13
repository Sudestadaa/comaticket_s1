package com.comaticket.productor.dto;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TicketMessageDTO {
    private String id;
    private String eventoId;
    private String usuarioId;
    private String nombreCliente;
    private Double precio;
    private String estado;
    private String efsPath;
    private String s3Key;
    private String s3Url;
    private LocalDateTime fechaCreacion;
}