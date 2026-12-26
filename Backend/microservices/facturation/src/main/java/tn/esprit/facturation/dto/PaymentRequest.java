package tn.esprit.facturation.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import tn.esprit.facturation.entity.PaymentMethod;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Corps de POST /api/invoices/{id}/payments */
public record PaymentRequest(
        @NotNull(message = "amount est obligatoire")
        @Positive(message = "amount doit être strictement positif")
        BigDecimal amount,

        @NotNull(message = "paymentDate est obligatoire")
        LocalDate paymentDate,

        @NotNull(message = "method est obligatoire (TRANSFER, CHECK, CASH ou CARD)")
        PaymentMethod method,

        @Size(max = 60, message = "reference : 60 caractères maximum")
        String reference          // facultatif : n° de chèque, de virement...
) {}
