package tn.esprit.facturation.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.servers.Server;
import io.swagger.v3.oas.models.responses.ApiResponse;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Documentation OpenAPI de MS2, affichée dans le Swagger de la Gateway.
 */
@Configuration
@OpenAPIDefinition(
        info = @Info(title = "FINPULSE - Facturation", version = "1.0.0",
                description = "Factures, émission et règlements"),
        servers = @Server(url = "/", description = "Serveur courant (Gateway)"),
        security = @SecurityRequirement(name = "bearerAuth"))
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP,
        scheme = "bearer", bearerFormat = "JWT")
public class OpenApiConfig {

    // Ajoute les codes d'erreur à tous les endpoints
    @Bean
    public OpenApiCustomizer codesErreur() {
        return api -> api.getPaths().values().forEach(path ->
                path.readOperations().forEach(operation -> operation.getResponses()
                        .addApiResponse("400", new ApiResponse().description("Données invalides"))
                        .addApiResponse("401", new ApiResponse().description("Jeton absent ou invalide"))
                        .addApiResponse("404", new ApiResponse().description("Ressource introuvable"))
                        .addApiResponse("409", new ApiResponse().description("Règle métier non respectée"))
                        .addApiResponse("503", new ApiResponse().description("Service indisponible"))));
    }
}