package tn.esprit.gateway.config;

import java.util.Collection;
import java.util.List;
import java.util.Map;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Sécurité de l'API Gateway (Gateway WebMVC, donc configuration servlet).
 *
 * La Gateway joue le rôle d'OAuth2 Resource Server : elle vérifie le jeton JWT
 * émis par Keycloak (signature, émetteur, expiration) avant de transmettre
 * la requête aux microservices.
 * Sans jeton valide : 401. Avec un jeton mais sans le rôle demandé : 403.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth
                        // Supervision et pages de repli des circuit breakers : accessibles sans jeton
                        .requestMatchers("/actuator/**", "/fallback/**").permitAll()
                        // Documentation Swagger : consultable sans jeton
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**", "/docs/**").permitAll()
                        // Gestion des entreprises et de leurs paramètres : réservée à l'ADMIN
                        .requestMatchers(HttpMethod.POST, "/entreprise/api/companies").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/entreprise/api/companies/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/entreprise/api/companies/**").hasRole("ADMIN")
                        // Toutes les autres requêtes exigent un jeton Keycloak valide
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth -> oauth
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(keycloakConverter())));
        return http.build();
    }

    private JwtAuthenticationConverter keycloakConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(this::keycloakRoles);
        return converter;
    }

    // Keycloak range les rôles dans realm_access.roles ; Spring attend le préfixe ROLE_
    private Collection<GrantedAuthority> keycloakRoles(Jwt jwt) {
        Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
        if (realmAccess == null || !(realmAccess.get("roles") instanceof List<?> roles)) {
            return List.of();
        }
        return roles.stream()
                .<GrantedAuthority>map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                .toList();
    }
}