package tn.esprit.tresorerie.Services;

import org.junit.jupiter.api.Test;
import tn.esprit.tresorerie.dto.event.TreasuryForecastUpdatedEvent;
import tn.esprit.tresorerie.entity.CashMovement;
import tn.esprit.tresorerie.entity.MovementStatus;
import tn.esprit.tresorerie.entity.MovementType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class TreasuryForecastCalculatorTest {

    @Test
    void calculatesMinimumBalanceFromInitialBalanceAndExpectedMovements() {
        UUID companyId = UUID.randomUUID();
        LocalDate today = LocalDate.of(2026, 12, 26);
        CashMovement realizedInflow = movement(
                MovementType.INFLOW, MovementStatus.REALIZED, "20.00", today.minusDays(1));
        CashMovement expectedOutflow = movement(
                MovementType.OUTFLOW, MovementStatus.EXPECTED, "50.00", today.plusDays(2));
        CashMovement expectedInflow = movement(
                MovementType.INFLOW, MovementStatus.EXPECTED, "30.00", today.plusDays(4));

        TreasuryForecastUpdatedEvent event = TreasuryForecastCalculator.calculate(
                companyId,
                new BigDecimal("100.00"),
                List.of(realizedInflow, expectedOutflow, expectedInflow),
                today);

        assertEquals(companyId, event.companyId());
        assertEquals(TreasuryForecastCalculator.HORIZON_DAYS, event.horizonDays());
        assertEquals(new BigDecimal("70.00"), event.minProjectedBalance());
        assertEquals(today.plusDays(2), event.minDate());
        assertNotNull(event.eventId());
        assertNotNull(event.generatedAt());
    }

    @Test
    void appliesOverdueExpectedMovementsAtStartAndIgnoresMovementsAfterHorizon() {
        LocalDate today = LocalDate.of(2026, 12, 26);
        CashMovement overdueOutflow = movement(
                MovementType.OUTFLOW, MovementStatus.EXPECTED, "25.00", today.minusDays(3));
        CashMovement beyondHorizonOutflow = movement(
                MovementType.OUTFLOW, MovementStatus.EXPECTED, "80.00",
                today.plusDays(TreasuryForecastCalculator.HORIZON_DAYS + 1));

        TreasuryForecastUpdatedEvent event = TreasuryForecastCalculator.calculate(
                UUID.randomUUID(),
                new BigDecimal("100.00"),
                List.of(overdueOutflow, beyondHorizonOutflow),
                today);

        assertEquals(new BigDecimal("75.00"), event.minProjectedBalance());
        assertEquals(today, event.minDate());
    }

    private CashMovement movement(
            MovementType type,
            MovementStatus status,
            String amount,
            LocalDate date) {
        CashMovement movement = new CashMovement();
        movement.setType(type);
        movement.setStatus(status);
        movement.setAmount(new BigDecimal(amount));
        movement.setDate(date);
        return movement;
    }
}
