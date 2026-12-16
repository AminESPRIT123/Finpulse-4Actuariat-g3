package tn.esprit.facturation.dto;

import tn.esprit.facturation.entity.PaymentMethod;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record PaymentResponse(
        UUID id,
        BigDecimal amount,
        LocalDate paymentDate,
        PaymentMethod method,
        String reference
) {}
