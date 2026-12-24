package tn.esprit.risques.Services;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.esprit.risques.Repository.RiskAlertRepository;
import tn.esprit.risques.dto.Entreprise;
import tn.esprit.risques.dto.Facture;
import tn.esprit.risques.dto.RiskAlertRequest;
import tn.esprit.risques.dto.RisqueResponse;
import tn.esprit.risques.entity.RiskAlert;
import tn.esprit.risques.entity.RiskStatus;
import tn.esprit.risques.exception.BadRequestException;
import tn.esprit.risques.exception.BusinessException;
import tn.esprit.risques.exception.ResourceNotFoundException;
import tn.esprit.risques.feignClient.EntrepriseClient;
import tn.esprit.risques.feignClient.FacturationClient;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class RiskAlertService {

    private final RiskAlertRepository repository;
    private final EntrepriseClient entrepriseClient;
    private final FacturationClient facturationClient;

    public RiskAlertService(RiskAlertRepository repository,
                            EntrepriseClient entrepriseClient,
                            FacturationClient facturationClient) {
        this.repository = repository;
        this.entrepriseClient = entrepriseClient;
        this.facturationClient = facturationClient;
    }

    // CREATE
    public RiskAlert createAlert(RiskAlertRequest request) {

        validate(request, null);

        RiskAlert alert = new RiskAlert();
        fillAlert(alert, request);

        alert.setStatus(
                request.getStatus() == null ? RiskStatus.OPEN : request.getStatus()
        );

        updateResolutionInformation(alert, request);

        return repository.save(alert);
    }

    // READ ALL (filtres optionnels companyId / factureId)
    @Transactional(readOnly = true)
    public List<RiskAlert> searchAlerts(UUID companyId, UUID factureId) {
        if (companyId != null && factureId != null) {
            return repository.findByCompanyIdAndFactureId(companyId, factureId);
        }
        if (companyId != null) {
            return repository.findByCompanyId(companyId);
        }
        if (factureId != null) {
            return repository.findByFactureId(factureId);
        }
        return repository.findAll();
    }

    // READ BY ID
    @Transactional(readOnly = true)
    public RiskAlert getAlertById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Risk alert not found with id: " + id));
    }

    // READ BY COMPANY
    @Transactional(readOnly = true)
    public List<RiskAlert> getAlertsByCompany(UUID companyId) {
        return repository.findByCompanyId(companyId);
    }

    // READ DETAILS : alerte + entreprise + facture (2 appels OpenFeign)
    public RisqueResponse getAlertDetails(Long id) {

        RiskAlert alert = getAlertById(id);

        Entreprise entreprise = entrepriseClient.findById(alert.getCompanyId());

        Facture facture = alert.getFactureId() == null
                ? null
                : facturationClient.findById(alert.getFactureId());

        return new RisqueResponse(
                alert.getId(),
                alert.getType(),
                alert.getSeverity(),
                alert.getStatus(),
                alert.getMessage(),
                entreprise,
                facture
        );
    }

    // UPDATE
    public RiskAlert updateAlert(Long id, RiskAlertRequest request) {

        RiskAlert alert = getAlertById(id);

        validate(request, id);

        fillAlert(alert, request);

        if (request.getStatus() != null) {
            alert.setStatus(request.getStatus());
        }

        updateResolutionInformation(alert, request);

        return repository.save(alert);
    }

    // DELETE
    public void deleteAlert(Long id) {
        RiskAlert alert = getAlertById(id);
        repository.delete(alert);
    }

    // ------------------------------------------------------------------ règles métier

    /**
     * Règle 1 : l'entreprise doit exister            -> 404 (Feign NotFound)
     * Règle 2 : la facture doit exister (si fournie) -> 404 (Feign NotFound)
     * Règle 3 : la facture ne doit pas être soldée   -> 409 BusinessException
     * Règle 4 : une seule alerte par (facture, type) -> 409 BusinessException
     * Règle 5 : la facture appartient à l'entreprise -> 400 BadRequestException
     */
    private void validate(RiskAlertRequest request, Long currentId) {

        entrepriseClient.findById(request.getCompanyId());                       // règle 1

        if (request.getFactureId() == null) {
            return;
        }

        Facture facture = facturationClient.findById(request.getFactureId());    // règle 2

        // règle 5 : facture d'une autre entreprise
        if (facture.companyId() != null
                && !facture.companyId().equals(request.getCompanyId())) {
            throw new BadRequestException(
                    "Cette facture n'appartient pas à l'entreprise indiquée");
        }

        // règle 3 : facture déjà soldée
        if (facture.remainingAmount() != null
                && facture.remainingAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(
                    "Cette facture est déjà soldée : aucun risque à signaler");
        }

        // règle 4 : doublon (en modification, on ignore l'alerte elle-même)
        boolean duplicate = currentId == null
                ? repository.existsByFactureIdAndType(
                request.getFactureId(), request.getType())
                : repository.existsByFactureIdAndTypeAndIdNot(
                request.getFactureId(), request.getType(), currentId);

        if (duplicate) {
            throw new BusinessException(
                    "Une alerte de ce type existe déjà pour cette facture");
        }
    }

    // ------------------------------------------------------------------ privé

    private void fillAlert(RiskAlert alert, RiskAlertRequest request) {
        alert.setCompanyId(request.getCompanyId());
        alert.setFactureId(request.getFactureId());
        alert.setType(request.getType());
        alert.setSeverity(request.getSeverity());
        alert.setMessage(request.getMessage());
        alert.setFactors(request.getFactors());
    }

    private void updateResolutionInformation(RiskAlert alert, RiskAlertRequest request) {

        if (alert.getStatus() == RiskStatus.RESOLVED) {
            alert.setResolutionComment(request.getResolutionComment());
            alert.setResolvedBy(request.getResolvedBy());

            if (alert.getResolvedAt() == null) {
                alert.setResolvedAt(LocalDateTime.now());
            }
        } else {
            alert.setResolutionComment(null);
            alert.setResolvedBy(null);
            alert.setResolvedAt(null);
        }
    }

    public List<RiskAlert> list(UUID companyId, RiskStatus status) {
        if (companyId != null && status != null) return repository.findByCompanyIdAndStatus(companyId, status);
        if (companyId != null) return repository.findByCompanyId(companyId);
        if (status != null) return repository.findByStatus(status);
        return repository.findAll();
    }

    public RiskAlert get(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Alerte introuvable : " + id));
    }

    @Transactional
    public RiskAlert takeCharge(Long id, String user) {
        RiskAlert a = get(id);
        if (a.getStatus() != RiskStatus.OPEN)
            throw new BusinessException("Alerte déjà prise en charge ou résolue");
        a.setStatus(RiskStatus.IN_PROGRESS);
        return repository.save(a);
    }

    @Transactional
    public RiskAlert resolve(Long id, String comment, String user) {
        if (comment == null || comment.isBlank())
            throw new BadRequestException("Le commentaire de résolution est obligatoire");
        RiskAlert a = get(id);
        if (a.getStatus() == RiskStatus.RESOLVED)
            throw new BusinessException("Alerte déjà résolue");
        a.setStatus(RiskStatus.RESOLVED);
        a.setResolutionComment(comment);
        a.setResolvedBy(user);
        a.setResolvedAt(LocalDateTime.now());
        return repository.save(a);
    }
}