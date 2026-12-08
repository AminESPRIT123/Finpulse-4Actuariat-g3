package tn.esprit.facturation.client;

import feign.FeignException;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;
import tn.esprit.facturation.exception.ResourceNotFoundException;
import tn.esprit.facturation.exception.ServiceUnavailableException;

/**
 * Fallback de S1. Il n'invente jamais de partenaire : il traduit la cause de l'échec
 * en exception métier (404 partenaire inconnu, 503 MS1 indisponible),
 * convertie en réponse HTTP par le GlobalExceptionHandler.
 */
@Component
public class EntrepriseClientFallbackFactory implements FallbackFactory<EntrepriseClient> {

    @Override
    public EntrepriseClient create(Throwable cause) {
        return id -> {
            if (cause instanceof FeignException.NotFound) {
                throw new ResourceNotFoundException("Partenaire " + id + " introuvable");
            }
            throw new ServiceUnavailableException(
                    "Service Entreprise & tiers indisponible : création de facture impossible, réessayez plus tard");
        };
    }
}
