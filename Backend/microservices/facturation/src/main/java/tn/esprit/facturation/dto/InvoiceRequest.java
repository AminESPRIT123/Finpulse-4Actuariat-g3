package tn.esprit.facturation.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import tn.esprit.facturation.entity.InvoiceType;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Corps de POST / PUT /api/invoices.
 * Le nom du partenaire n'est plus envoyé par le client : il est lu dans MS1 (OpenFeign).
 */
public record InvoiceRequest(
        @NotNull(message = "companyId est obligatoire")
        UUID companyId,                 // provisoire : viendra du JWT

        @NotNull(message = "partnerId est obligatoire")
        UUID partnerId,                 // validé auprès de MS1 (GET /api/partners/{id})

        @NotNull(message = "type est obligatoire (CUSTOMER ou SUPPLIER)")
        InvoiceType type,

        @NotNull(message = "issueDate est obligatoire")
        LocalDate issueDate,

        @NotNull(message = "dueDate est obligatoire")
        LocalDate dueDate,

        @NotEmpty(message = "la facture doit contenir au moins une ligne")
        List<@Valid InvoiceLineRequest> lines
) {}
