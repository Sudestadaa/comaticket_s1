package com.comaticket.service;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.comaticket.dto.EstadisticasEventoDTO;
import com.comaticket.dto.TicketRequest;
import com.comaticket.dto.TicketUpdateRequest;
import com.comaticket.model.Ticket;
import com.comaticket.repository.TicketRepository;

@Service
public class TicketService {

    private final TicketRepository ticketRepository;
    private final EfsService efsService;
    private final S3Service s3Service;
    private final ProductorClientService productorClientService;

    public TicketService(TicketRepository ticketRepository, EfsService efsService,
                         S3Service s3Service, ProductorClientService productorClientService) {
        this.ticketRepository = ticketRepository;
        this.efsService = efsService;
        this.s3Service = s3Service;
        this.productorClientService = productorClientService;
    }

    public Ticket generarTicket(TicketRequest request) {
        String ticketId = "TCK-" + System.currentTimeMillis();
        String estadoInicial = "RESERVADO";

        String efsPath = efsService.generarYGuardarEnEfs(
                request.getEventoId(), request.getUsuarioId(), ticketId,
                request.getNombreCliente(), request.getPrecio(), estadoInicial
        );

        String s3Key = String.format("%s/%s/%s.pdf", request.getEventoId(), request.getUsuarioId(), ticketId);
        String s3Url;

        try {
            s3Url = s3Service.subirArchivo(s3Key, new File(efsPath));
        } catch (Exception e) {
            System.err.println("Aviso S3: No se pudo conectar a AWS S3 -> " + e.getMessage());
            s3Url = "https://comaticket-s2.s3.amazonaws.com/" + s3Key;
        }

        Ticket ticket = Ticket.builder()
                .id(ticketId)
                .eventoId(request.getEventoId())
                .usuarioId(request.getUsuarioId())
                .nombreCliente(request.getNombreCliente())
                .precio(request.getPrecio())
                .estado(estadoInicial)
                .efsPath(efsPath)
                .s3Key(s3Key)
                .s3Url(s3Url)
                .fechaCreacion(LocalDateTime.now())
                .build();

        Ticket ticketGuardado = ticketRepository.save(ticket);

        // Enviar al microservicio ms-productor
        productorClientService.enviarTicketAProductor(ticketGuardado);

        return ticketGuardado;
    }

    public Ticket subirTicketAS3(String ticketId) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new RuntimeException("Ticket no encontrado: " + ticketId));

        File archivoEfs = new File(ticket.getEfsPath());
        if (!archivoEfs.exists()) {
            efsService.generarYGuardarEnEfs(
                    ticket.getEventoId(), ticket.getUsuarioId(), ticket.getId(),
                    ticket.getNombreCliente(), ticket.getPrecio(), ticket.getEstado()
            );
        }

        try {
            String url = s3Service.subirArchivo(ticket.getS3Key(), archivoEfs);
            ticket.setS3Url(url);
        } catch (Exception e) {
            System.err.println("Aviso S3 en subir-s3: " + e.getMessage());
        }

        return ticketRepository.save(ticket);
    }

    public byte[] descargarTicket(String ticketId) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new RuntimeException("Ticket no encontrado: " + ticketId));
        return obtenerBytesTicket(ticket);
    }

    public byte[] descargarTicketsPorUsuario(String usuarioId) {
        List<Ticket> tickets = ticketRepository.findByUsuarioId(usuarioId);
        if (tickets.isEmpty()) {
            throw new RuntimeException("No existen tickets para el usuario: " + usuarioId);
        }
        return empaquetarTicketsEnZip(tickets);
    }

    public byte[] descargarTicketsPorEvento(String eventoId) {
        List<Ticket> tickets = ticketRepository.findByEventoId(eventoId);
        if (tickets.isEmpty()) {
            throw new RuntimeException("No existen tickets para el evento: " + eventoId);
        }
        return empaquetarTicketsEnZip(tickets);
    }

    private byte[] obtenerBytesTicket(Ticket ticket) {
        try {
            return s3Service.descargarArchivo(ticket.getS3Key());
        } catch (Exception e) {
            try {
                return Files.readAllBytes(Paths.get(ticket.getEfsPath()));
            } catch (Exception ex) {
                throw new RuntimeException("Error al leer el archivo en S3 y EFS: " + ex.getMessage());
            }
        }
    }

    private byte[] empaquetarTicketsEnZip(List<Ticket> tickets) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream();
             ZipOutputStream zos = new ZipOutputStream(baos)) {
            for (Ticket t : tickets) {
                byte[] pdfBytes = obtenerBytesTicket(t);
                ZipEntry entry = new ZipEntry(t.getId() + ".pdf");
                zos.putNextEntry(entry);
                zos.write(pdfBytes);
                zos.closeEntry();
            }
            zos.finish();
            return baos.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException("Error al generar ZIP de tickets: " + e.getMessage(), e);
        }
    }

    public Ticket modificarTicket(String ticketId, TicketUpdateRequest updateRequest) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new RuntimeException("Ticket no encontrado"));

        ticket.setNombreCliente(updateRequest.getNombreCliente());
        ticket.setPrecio(updateRequest.getPrecio());
        ticket.setEstado(updateRequest.getEstado());

        efsService.generarYGuardarEnEfs(
                ticket.getEventoId(), ticket.getUsuarioId(), ticket.getId(),
                ticket.getNombreCliente(), ticket.getPrecio(), ticket.getEstado()
        );

        try {
            String s3Url = s3Service.subirArchivo(ticket.getS3Key(), new File(ticket.getEfsPath()));
            ticket.setS3Url(s3Url);
        } catch (Exception e) {
            System.err.println("Aviso S3 en PUT: " + e.getMessage());
        }

        Ticket actualizado = ticketRepository.save(ticket);
        productorClientService.enviarTicketAProductor(actualizado);
        return actualizado;
    }

    public void eliminarTicket(String ticketId) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new RuntimeException("Ticket no encontrado"));

        efsService.eliminarDeEfs(ticket.getEfsPath());
        try {
            s3Service.eliminarArchivo(ticket.getS3Key());
        } catch (Exception e) {
            System.err.println("Aviso S3 en DELETE: " + e.getMessage());
        }
        ticketRepository.delete(ticket);
    }

    public List<Ticket> consultarHistorial(String eventoId, String usuarioId) {
        if (eventoId != null && usuarioId != null) {
            return ticketRepository.findByEventoIdAndUsuarioId(eventoId, usuarioId);
        } else if (eventoId != null) {
            return ticketRepository.findByEventoId(eventoId);
        } else if (usuarioId != null) {
            return ticketRepository.findByUsuarioId(usuarioId);
        }
        return ticketRepository.findAll();
    }

    public EstadisticasEventoDTO obtenerEstadisticas(String eventoId) {
        List<Ticket> tickets = ticketRepository.findByEventoId(eventoId);

        long reservas = tickets.stream().filter(t -> "RESERVADO".equalsIgnoreCase(t.getEstado())).count();
        long confirmados = tickets.stream().filter(t -> "CONFIRMADO".equalsIgnoreCase(t.getEstado())).count();
        long cancelados = tickets.stream().filter(t -> "CANCELADO".equalsIgnoreCase(t.getEstado())).count();
        double ingresos = tickets.stream()
                .filter(t -> !"CANCELADO".equalsIgnoreCase(t.getEstado()))
                .mapToDouble(Ticket::getPrecio)
                .sum();

        return EstadisticasEventoDTO.builder()
                .eventoId(eventoId)
                .totalReservas(reservas)
                .totalConfirmados(confirmados)
                .totalCancelados(cancelados)
                .ingresosTotales(ingresos)
                .build();
    }

    public String subirMultipartFileAS3(String evento, String usuarioId, MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("El archivo está vacío");
        }
        String fileName = file.getOriginalFilename();
        if (fileName == null || fileName.isBlank()) {
            fileName = "archivo.pdf";
        }
        fileName = fileName.replace("\\", "/");
        fileName = fileName.substring(fileName.lastIndexOf("/") + 1);

        String s3Key = String.format("%s/%s/%s", evento, usuarioId, fileName);
        Path tempPath = Files.createTempFile("upload-", ".pdf");

        try {
            file.transferTo(tempPath.toFile());
            return s3Service.subirArchivo(s3Key, tempPath.toFile());
        } finally {
            Files.deleteIfExists(tempPath);
        }
    }
}
