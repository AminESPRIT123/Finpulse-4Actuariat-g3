package tn.esprit.facturation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

public record InvoiceLineRequest(
        @NotBlank(message = "description est obligatoire")
        String description,

        @Positive(message = "quantity doit être strictement positive")
        int quantity,

        @NotNull(message = "unitPrice est obligatoire")
        @PositiveOrZero(message = "unitPrice ne peut pas être négatif")
        BigDecimal unitPrice,

        @NotNull(message = "vatRate est obligatoire")
        @PositiveOrZero(message = "vatRate ne peut pas être négatif")
        BigDecimal vatRate
) {}
