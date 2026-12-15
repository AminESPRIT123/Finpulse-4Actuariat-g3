package tn.esprit.facturation.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.UUID;

/**
 * S1 : Facturation -> Entreprise & tiers.
 * "entreprise" = spring.application.name de MS1, résolu par Eureka (aucune URL en dur).
 */
@FeignClient(name = "entreprise", fallbackFactory = EntrepriseClientFallbackFactory.class)
public interface EntrepriseClient {

    @GetMapping("/api/partners/{id}")
    PartnerDto getPartner(@PathVariable("id") UUID id);
}