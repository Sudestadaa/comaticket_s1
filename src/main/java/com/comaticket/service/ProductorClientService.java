package com.comaticket.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import com.comaticket.model.Ticket;

@Service
public class ProductorClientService {

    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${productor.service.url}")
    private String productorUrl;

    public void enviarTicketAProductor(Ticket ticket) {
        String url = productorUrl + "/api/productor/enviar";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        // Reenviar el IdToken JWT de Azure AD B2C hacia ms-productor
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth instanceof JwtAuthenticationToken jwtAuth) {
            headers.setBearerAuth(jwtAuth.getToken().getTokenValue());
        }

        HttpEntity<Ticket> request = new HttpEntity<>(ticket, headers);
        restTemplate.postForEntity(url, request, String.class);
    }
}
