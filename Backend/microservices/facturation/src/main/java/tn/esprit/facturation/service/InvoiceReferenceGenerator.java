package tn.esprit.facturation.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Génère la référence d'une facture : préfixe + 8 caractères.
 * Le préfixe vient du Config Server (config-repo/facturation.properties) et change
 * sans redémarrage : @RefreshScope recrée ce bean après POST /actuator/refresh.
 */
@Component
@RefreshScope
public class InvoiceReferenceGenerator {

    private final String prefix;

    public InvoiceReferenceGenerator(@Value("${finpulse.facturation.reference-prefix:FAC-}") String prefix) {
        this.prefix = prefix;
    }

    public String next() {
        return prefix + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }
}
