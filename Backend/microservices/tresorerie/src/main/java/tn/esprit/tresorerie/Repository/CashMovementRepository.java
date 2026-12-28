package tn.esprit.tresorerie.Repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.tresorerie.entity.CashMovement;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CashMovementRepository extends JpaRepository<CashMovement, UUID> {

    List<CashMovement> findByCompanyId(UUID companyId);

    List<CashMovement> findByCompanyIdAndDateBetween(UUID companyId, LocalDate from, LocalDate to);

    boolean existsBySourceId(UUID sourceId);

    Optional<CashMovement> findBySourceId(UUID sourceId);
}