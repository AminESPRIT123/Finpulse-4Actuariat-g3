package tn.esprit.risques.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.UUID;

import tn.esprit.risques.dto.Entreprise;
import tn.esprit.risques.dto.Facture;
import tn.esprit.risques.dto.RiskAlertRequest;
import tn.esprit.risques.dto.RisqueResponse;
import tn.esprit.risques.entity.RiskAlert;
import tn.esprit.risques.entity.RiskStatus;
import tn.esprit.risques.feignClient.EntrepriseClient;
import tn.esprit.risques.feignClient.FacturationClient;
import tn.esprit.risques.Repository.RiskAlertRepository;

import java.time.LocalDateTime;
import java.util.List;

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

        // Appels Feign AVANT toute écriture en base (404 géré par FeignExceptionHandler)
        validateRemoteReferences(request);

        RiskAlert alert = new RiskAlert();
        fillAlert(alert, request);

        alert.setStatus(
                request.getStatus() == null
                        ? RiskStatus.OPEN
                        : request.getStatus()
        );

        updateResolutionInformation(alert, request);

        return repository.save(alert);
    }

    // READ ALL
    @Transactional(readOnly = true)
    public List<RiskAlert> getAllAlerts() {
        return repository.findAll();
    }

    // READ BY ID
    @Transactional(readOnly = true)
    public RiskAlert getAlertById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Risk alert not found with id: " + id
                ));
    }

    // READ BY COMPANY
    @Transactional(readOnly = true)
    public List<RiskAlert> getAlertsByCompany(UUID companyId) {
        return repository.findByCompanyId(companyId);
    }

    // READ DETAILS : alerte + entreprise + facture (appels OpenFeign)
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

        validateRemoteReferences(request);

        RiskAlert alert = getAlertById(id);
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

    // ------------------------------------------------------------------ privé

    // Vérifie que l'entreprise (et la facture si fournie) existent dans les autres microservices
    private void validateRemoteReferences(RiskAlertRequest request) {
        entrepriseClient.findById(request.getCompanyId());

        if (request.getFactureId() != null) {
            facturationClient.findById(request.getFactureId());
        }
    }

    // Copie les champs communs à la création et à la modification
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
}