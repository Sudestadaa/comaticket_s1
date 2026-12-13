package com.comaticket.config;

import java.util.Collection;
import java.util.Collections;
import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtDecoders;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private static final String ROLES_CLAIM = "extension_Roles";

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .cors(Customizer.withDefaults())
            .authorizeHttpRequests(authorize -> authorize
                .requestMatchers("/actuator/health").permitAll()
                // ROL USUARIO (y ADMIN): autorizados solo para descargar tickets
                .requestMatchers(HttpMethod.GET,
                    "/api/tickets/*/descargar",
                    "/api/tickets/descargar/usuario/*",
                    "/api/tickets/descargar/evento/*"
                ).hasAnyRole("USUARIO", "ADMIN")
                // ROL ADMIN: autorizado al resto de endpoints
                .requestMatchers("/api/tickets/**").hasRole("ADMIN")
                .anyRequest().hasRole("ADMIN")
            )
            .oauth2ResourceServer(oauth2 -> oauth2
                .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter()))
            );

        return http.build();
    }

    @Bean
    JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(this::extractAuthoritiesFromRoleClaim);
        return converter;
    }

    private Collection<GrantedAuthority> extractAuthoritiesFromRoleClaim(Jwt jwt) {
        Object rawRole = jwt.getClaim(ROLES_CLAIM);
        if (rawRole == null) {
            return Collections.emptyList();
        }

        if (rawRole instanceof String roleStr && !roleStr.isBlank()) {
            String normalized = roleStr.trim().toUpperCase();
            if (!normalized.startsWith("ROLE_")) {
                normalized = "ROLE_" + normalized;
            }
            return List.of(new SimpleGrantedAuthority(normalized));
        }

        if (rawRole instanceof Collection<?> roleCollection) {
            return roleCollection.stream()
                .filter(item -> item != null && !item.toString().isBlank())
                .map(item -> {
                    String normalized = item.toString().trim().toUpperCase();
                    return normalized.startsWith("ROLE_") ? normalized : "ROLE_" + normalized;
                })
                .map(SimpleGrantedAuthority::new)
                .map(GrantedAuthority.class::cast)
                .toList();
        }

        return Collections.emptyList();
    }

    @Bean
    JwtDecoder jwtDecoder() {
        return JwtDecoders.fromIssuerLocation(
            "https://comaticket2580.b2clogin.com/tfp/fd5e5010-aabe-4b4b-88a1-f7018fd77010/b2c_1_comaticket-fu/v2.0/"
        );
    }
}
