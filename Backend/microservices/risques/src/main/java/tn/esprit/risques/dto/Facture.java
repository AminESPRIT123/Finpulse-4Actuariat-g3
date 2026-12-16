package tn.esprit.risques.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record Facture(
        UUID id,
        String reference,
        UUID companyId,
        UUID partnerId,
        String partnerName,
        String type,                 // CUSTOMER ou SUPPLIER
        LocalDate issueDate,
        LocalDate dueDate,
        BigDecimal totalAmount,
        BigDecimal paidAmount,
        BigDecimal remainingAmount,
        String status,               // DRAFT, ...
        List<FactureLigne> lines
) {}