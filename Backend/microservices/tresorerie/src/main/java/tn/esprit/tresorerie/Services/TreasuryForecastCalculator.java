package tn.esprit.tresorerie.Services;

import tn.esprit.tresorerie.dto.event.TreasuryForecastUpdatedEvent;
import tn.esprit.tresorerie.entity.CashMovement;
import tn.esprit.tresorerie.entity.MovementStatus;
import tn.esprit.tresorerie.entity.MovementType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.UUID;

public final class TreasuryForecastCalculator {

    public static final int HORIZON_DAYS = 30;

    private TreasuryForecastCalculator() {
    }

    public static TreasuryForecastUpdatedEvent calculate(
            UUID companyId,
            BigDecimal initialBalance,
            List<CashMovement> movements,
            LocalDate today) {
        Objects.requireNonNull(companyId, "companyId ne doit pas être null");
        Objects.requireNonNull(initialBalance, "Le solde initial de l'entreprise ne doit pas être null");
        Objects.requireNonNull(movements, "movements ne doit pas être null");
        Objects.requireNonNull(today, "today ne doit pas être null");

        BigDecimal balance = initialBalance;
        Map<LocalDate, BigDecimal> expectedMovements = new TreeMap<>();

        for (CashMovement movement : movements) {
            BigDecimal amount = signedAmount(movement);
            if (movement.getStatus() == MovementStatus.REALIZED) {
                balance = balance.add(amount);
            } else {
                LocalDate movementDate = movement.getDate().isBefore(today) ? today : movement.getDate();
                if (!movementDate.isAfter(today.plusDays(HORIZON_DAYS))) {
                    expectedMovements.merge(movementDate, amount, BigDecimal::add);
                }
            }
        }

        BigDecimal minimumBalance = null;
        LocalDate minimumDate = today;
        for (int day = 0; day <= HORIZON_DAYS; day++) {
            LocalDate date = today.plusDays(day);
            balance = balance.add(expectedMovements.getOrDefault(date, BigDecimal.ZERO));
            if (minimumBalance == null || balance.compareTo(minimumBalance) < 0) {
                minimumBalance = balance;
                minimumDate = date;
            }
        }

        return TreasuryForecastUpdatedEvent.forCompany(
                companyId,
                HORIZON_DAYS,
                minimumBalance,
                minimumDate);
    }

    private static BigDecimal signedAmount(CashMovement movement) {
        BigDecimal amount = Objects.requireNonNull(movement.getAmount(), "Le montant du mouvement ne doit pas être null");
        return movement.getType() == MovementType.INFLOW ? amount : amount.negate();
    }
}
