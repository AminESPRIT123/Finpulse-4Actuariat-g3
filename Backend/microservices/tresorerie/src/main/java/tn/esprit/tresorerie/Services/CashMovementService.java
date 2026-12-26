package tn.esprit.tresorerie.Services;

import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import feign.FeignException;
import tn.esprit.tresorerie.Repository.CashMovementRepository;
import tn.esprit.tresorerie.client.CompanyClient;
import tn.esprit.tresorerie.dto.CashMovementRequest;
import tn.esprit.tresorerie.dto.CashMovementResponse;
import tn.esprit.tresorerie.dto.CompanyResponse;
import tn.esprit.tresorerie.dto.event.InvoiceCreatedEvent;
import tn.esprit.tresorerie.dto.event.TreasuryForecastUpdatedEvent;
import tn.esprit.tresorerie.entity.CashMovement;
import tn.esprit.tresorerie.entity.MovementStatus;
import tn.esprit.tresorerie.entity.MovementType;
import tn.esprit.tresorerie.entity.SourceType;
import tn.esprit.tresorerie.exception.BusinessException;
import tn.esprit.tresorerie.exception.ResourceNotFoundException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CashMovementService {

    private final CashMovementRepository repository;
    private final CompanyClient companyClient;
    private final ApplicationEventPublisher eventPublisher;

    // CREATE : toujours MANUAL (US6 : saisie manuelle)
    @Transactional
    public CashMovementResponse create(CashMovementRequest req) {
        CompanyResponse company = getCompany(req.companyId());
        CashMovement movement = new CashMovement();
        apply(movement, req);
        movement.setSourceType(SourceType.MANUAL);
        CashMovement saved = repository.save(movement);
        publishForecastUpdated(saved.getCompanyId(), company.initialBalance());
        return toResponse(saved);
    }

    @Transactional
    public void createFromInvoice(InvoiceCreatedEvent event) {
        if (repository.existsBySourceId(event.invoiceId())) {
            return;
        }

        MovementType movementType = switch (event.invoiceType()) {
            case "CUSTOMER" -> MovementType.INFLOW;
            case "SUPPLIER" -> MovementType.OUTFLOW;
            default -> throw new IllegalArgumentException(
                    "Type de facture inconnu : " + event.invoiceType());
        };

        CashMovement movement = new CashMovement();
        movement.setCompanyId(event.companyId());
        movement.setType(movementType);
        movement.setAmount(event.amount());
        movement.setDate(event.dueDate());
        movement.setStatus(MovementStatus.EXPECTED);
        movement.setSourceType(SourceType.INVOICE);
        movement.setSourceId(event.invoiceId());
        repository.save(movement);
        publishForecastUpdated(movement.getCompanyId());
    }

    // READ : un mouvement
    @Transactional(readOnly = true)
    public CashMovementResponse getById(UUID id) {
        return toResponse(find(id));
    }

    // READ : liste, avec filtre optionnel par période
    @Transactional(readOnly = true)
    public List<CashMovementResponse> list(UUID companyId, LocalDate from, LocalDate to) {
        getCompany(companyId);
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
        CompanyResponse company = getCompany(req.companyId());
        apply(movement, req);
        CashMovement saved = repository.save(movement);
        publishForecastUpdated(saved.getCompanyId(), company.initialBalance());
        return toResponse(saved);
    }

    // DELETE : uniquement les mouvements manuels
    @Transactional
    public void delete(UUID id) {
        CashMovement movement = find(id);
        checkManual(movement);
        UUID companyId = movement.getCompanyId();
        repository.delete(movement);
        publishForecastUpdated(companyId);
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

    private void publishForecastUpdated(UUID companyId) {
        publishForecastUpdated(companyId, getCompany(companyId).initialBalance());
    }

    private void publishForecastUpdated(UUID companyId, BigDecimal initialBalance) {
        TreasuryForecastUpdatedEvent event = TreasuryForecastCalculator.calculate(
                companyId,
                initialBalance,
                repository.findByCompanyId(companyId),
                LocalDate.now());
        eventPublisher.publishEvent(event);
    }

    private CashMovementResponse toResponse(CashMovement m) {
        return new CashMovementResponse(
                m.getId(), m.getCompanyId(), m.getType(), m.getAmount(),
                m.getDate(), m.getStatus(), m.getSourceType(), m.getSourceId());
    }

    private CompanyResponse getCompany(UUID companyId) {
        try {
            return companyClient.getCompany(companyId);
        } catch (FeignException.NotFound exception) {
            throw new ResourceNotFoundException("Entreprise introuvable : " + companyId);
        } catch (FeignException.ServiceUnavailable
                 | FeignException.BadGateway
                 | FeignException.GatewayTimeout exception) {
            throw new BusinessException(
                    "Le service Entreprise est actuellement indisponible");
        }
    }
}