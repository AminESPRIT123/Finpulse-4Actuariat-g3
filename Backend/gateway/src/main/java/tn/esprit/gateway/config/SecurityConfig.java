package tn.esprit.gateway.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Sécurité de l'API Gateway (Gateway WebMVC, donc configuration servlet).
 *
 * La Gateway joue le rôle d'OAuth2 Resource Server : elle vérifie le jeton JWT
 * émis par Keycloak (signature, émetteur, expiration) avant de transmettre
 * la requête aux microservices. L'émetteur est défini par
 * spring.security.oauth2.resourceserver.jwt.issuer-uri (application.properties).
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
                // Toutes les autres requêtes exigent un jeton Keycloak valide
                .anyRequest().authenticated())
            .oauth2ResourceServer(oauth -> oauth.jwt(Customizer.withDefaults()));
        return http.build();
    }
}
