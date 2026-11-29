package tn.esprit.tresorerie.Services;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.tresorerie.Repository.CashMovementRepository;
import tn.esprit.tresorerie.dto.CashMovementRequest;
import tn.esprit.tresorerie.dto.CashMovementResponse;
import tn.esprit.tresorerie.entity.CashMovement;
import tn.esprit.tresorerie.entity.SourceType;
import tn.esprit.tresorerie.exception.BusinessException;
import tn.esprit.tresorerie.exception.ResourceNotFoundException;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CashMovementService {

    private final CashMovementRepository repository;

    // CREATE : toujours MANUAL (US6 : saisie manuelle)
    @Transactional
    public CashMovementResponse create(CashMovementRequest req) {
        CashMovement movement = new CashMovement();
        apply(movement, req);
        movement.setSourceType(SourceType.MANUAL);
        return toResponse(repository.save(movement));
    }

    // READ : un mouvement
    @Transactional(readOnly = true)
    public CashMovementResponse getById(UUID id) {
        return toResponse(find(id));
    }

    // READ : liste, avec filtre optionnel par période
    @Transactional(readOnly = true)
    public List<CashMovementResponse> list(UUID companyId, LocalDate from, LocalDate to) {
        if ((from == null) != (to == null)) {
            throw new IllegalArgumentException("Les paramètres 'from' et 'to' doivent être fournis ensemble");
        }
        if (from != null && from.isAfter(to)) {
            throw new IllegalArgumentException("'from' doit être antérieure ou égale à 'to'");
        }

        List<CashMovement> result = (from != null)
                ? repository.findByCompanyIdAndDateBetween(companyId, from, to)
                : repository.findByCompanyId(companyId);

        return result.stream().map(this::toResponse).toList();
    }

    // UPDATE : uniquement les mouvements manuels
    @Transactional
    public CashMovementResponse update(UUID id, CashMovementRequest req) {
        CashMovement movement = find(id);
        checkManual(movement);
        apply(movement, req);
        return toResponse(repository.save(movement));
    }

    // DELETE : uniquement les mouvements manuels
    @Transactional
    public void delete(UUID id) {
        CashMovement movement = find(id);
        checkManual(movement);
        repository.delete(movement);
    }

    // ---------- Méthodes privées ----------

    private CashMovement find(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Mouvement introuvable : " + id));
    }

    // Un mouvement issu d'une facture est géré par les événements RabbitMQ
    private void checkManual(CashMovement movement) {
        if (movement.getSourceType() != SourceType.MANUAL) {
            throw new BusinessException(
                    "Un mouvement issu d'une facture ne peut pas être modifié ou supprimé manuellement");
        }
    }

    private void apply(CashMovement movement, CashMovementRequest req) {
        movement.setCompanyId(req.companyId());
        movement.setType(req.type());
        movement.setAmount(req.amount());
        movement.setDate(req.date());
        movement.setStatus(req.status());
    }

    private CashMovementResponse toResponse(CashMovement m) {
        return new CashMovementResponse(
                m.getId(), m.getCompanyId(), m.getType(), m.getAmount(),
                m.getDate(), m.getStatus(), m.getSourceType(), m.getSourceId());
    }
}