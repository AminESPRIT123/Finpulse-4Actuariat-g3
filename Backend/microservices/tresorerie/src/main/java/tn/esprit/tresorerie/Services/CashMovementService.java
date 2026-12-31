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
import tn.esprit.tresorerie.dto.event.PaymentRecordedEvent;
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
        validateDateStatus(req);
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

        CashMovement movement = invoiceMovement(
                event.companyId(), event.invoiceType(), event.invoiceId());
        movement.setAmount(event.amount());
        movement.setDate(event.dueDate());
        movement.setStatus(MovementStatus.EXPECTED);
        repository.save(movement);
        publishForecastUpdated(movement.getCompanyId());
    }

    /**
     * Règlement d'une facture (PaymentRecorded, MS2).
     * - Partiel : un mouvement réalisé du montant réglé + le mouvement prévu ramené au reste à payer.
     * - Solde : le mouvement prévu devient réalisé. Il n'est pas supprimé, pour qu'un InvoiceCreated
     *   reçu en double ou en retard ne recrée pas de mouvement prévu.
     * Si le règlement arrive avant la facture (queues indépendantes), le mouvement est créé ici.
     */
    @Transactional
    public void applyPayment(PaymentRecordedEvent event) {
        CashMovement invoiceMovement = repository.findBySourceId(event.invoiceId())
                .orElseGet(() -> invoiceMovement(
                        event.companyId(), event.invoiceType(), event.invoiceId()));

        // Message déjà traité (RabbitMQ peut livrer deux fois le même message)
        if (invoiceMovement.getStatus() == MovementStatus.REALIZED
                || repository.existsBySourceId(event.eventId())) {
            return;
        }

        if (event.remainingAmount().signum() > 0) {
            CashMovement payment = invoiceMovement(
                    event.companyId(), event.invoiceType(), event.eventId());
            payment.setAmount(event.amount());
            payment.setDate(event.paymentDate());
            payment.setStatus(MovementStatus.REALIZED);
            repository.save(payment);

            invoiceMovement.setAmount(event.remainingAmount());
            invoiceMovement.setDate(event.dueDate());
            invoiceMovement.setStatus(MovementStatus.EXPECTED);
        } else {
            invoiceMovement.setAmount(event.amount());
            invoiceMovement.setDate(event.paymentDate());
            invoiceMovement.setStatus(MovementStatus.REALIZED);
        }
        repository.save(invoiceMovement);
        publishForecastUpdated(event.companyId());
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
        validateDateStatus(req);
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

    private CashMovement invoiceMovement(UUID companyId, String invoiceType, UUID sourceId) {
        CashMovement movement = new CashMovement();
        movement.setCompanyId(companyId);
        movement.setType(switch (invoiceType) {
            case "CUSTOMER" -> MovementType.INFLOW;
            case "SUPPLIER" -> MovementType.OUTFLOW;
            default -> throw new IllegalArgumentException("Type de facture inconnu : " + invoiceType);
        });
        movement.setSourceType(SourceType.INVOICE);
        movement.setSourceId(sourceId);
        return movement;
    }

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

    private void validateDateStatus(CashMovementRequest req) {
        LocalDate today = LocalDate.now();
        if (req.status() == MovementStatus.REALIZED && req.date().isAfter(today)) {
            throw new IllegalArgumentException(
                    "Un mouvement réalisé ne peut pas avoir une date future");
        }
        if (req.status() == MovementStatus.EXPECTED && req.date().isBefore(today)) {
            throw new IllegalArgumentException(
                    "Un mouvement prévu ne peut pas avoir une date passée");
        }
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