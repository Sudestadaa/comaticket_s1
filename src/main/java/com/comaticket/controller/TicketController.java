package com.comaticket.controller;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.comaticket.dto.EstadisticasEventoDTO;
import com.comaticket.dto.TicketRequest;
import com.comaticket.dto.TicketUpdateRequest;
import com.comaticket.model.Ticket;
import com.comaticket.service.TicketService;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {

    private final TicketService ticketService;

    public TicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    // --- SOLO ROL ADMIN ---

    @PostMapping("/generar")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Ticket> generarTicket(@RequestBody TicketRequest request) {
        return ResponseEntity.ok(ticketService.generarTicket(request));
    }

    @PostMapping("/{id}/subir-s3")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Ticket> subirS3(@PathVariable String id) {
        return ResponseEntity.ok(ticketService.subirTicketAS3(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Ticket> modificarTicket(@PathVariable String id, @RequestBody TicketUpdateRequest request) {
        return ResponseEntity.ok(ticketService.modificarTicket(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<String> eliminarTicket(@PathVariable String id) {
        ticketService.eliminarTicket(id);
        return ResponseEntity.ok("Ticket " + id + " eliminado con éxito de EFS, S3 y la base de datos.");
    }

    @GetMapping("/historial")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<Ticket>> consultarHistorial(
            @RequestParam(required = false) String eventoId,
            @RequestParam(required = false) String usuarioId) {
        return ResponseEntity.ok(ticketService.consultarHistorial(eventoId, usuarioId));
    }

    @GetMapping("/estadisticas/{eventoId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<EstadisticasEventoDTO> obtenerEstadisticas(@PathVariable String eventoId) {
        return ResponseEntity.ok(ticketService.obtenerEstadisticas(eventoId));
    }

    @PostMapping(value = "/subir-archivo-directo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity> subirArchivoDirecto(
            @RequestParam("file") MultipartFile file,
            @RequestParam("evento") String evento,
            @RequestParam("usuarioId") String usuarioId) throws IOException {

        String s3Url = ticketService.subirMultipartFileAS3(evento, usuarioId, file);
        Map<String, String> response = new HashMap<>();
        response.put("mensaje", "Archivo subido exitosamente a S3");
        response.put("s3Key", evento + "/" + usuarioId + "/" + file.getOriginalFilename());
        response.put("s3Url", s3Url);
        return ResponseEntity.ok(response);
    }

    // --- ROL USUARIO Y ROL ADMIN (DESCARGAS) ---

    @GetMapping("/{id}/descargar")
    @PreAuthorize("hasAnyRole('USUARIO', 'ADMIN')")
    public ResponseEntity<byte[]> descargarTicket(@PathVariable String id) {
        byte[] pdfContent = ticketService.descargarTicket(id);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + id + ".pdf\"")
                .body(pdfContent);
    }

    @GetMapping("/descargar/usuario/{usuarioId}")
    @PreAuthorize("hasAnyRole('USUARIO', 'ADMIN')")
    public ResponseEntity<byte[]> descargarPorUsuario(@PathVariable String usuarioId) {
        byte[] zipContent = ticketService.descargarTicketsPorUsuario(usuarioId);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"tickets-usuario-" + usuarioId + ".zip\"")
                .body(zipContent);
    }

    @GetMapping("/descargar/evento/{eventoId}")
    @PreAuthorize("hasAnyRole('USUARIO', 'ADMIN')")
    public ResponseEntity<byte[]> descargarPorEvento(@PathVariable String eventoId) {
        byte[] zipContent = ticketService.descargarTicketsPorEvento(eventoId);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"tickets-evento-" + eventoId + ".zip\"")
                .body(zipContent);
    }
}
