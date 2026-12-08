package tn.esprit.facturation.client;

import java.util.UUID;

/**
 * Copie locale de la réponse de MS1 (GET /api/partners/{id}).
 * Pas de librairie partagée : chaque service garde ses propres DTO.
 */
public record PartnerDto(UUID id, UUID companyId, String type, String name, String status) { }