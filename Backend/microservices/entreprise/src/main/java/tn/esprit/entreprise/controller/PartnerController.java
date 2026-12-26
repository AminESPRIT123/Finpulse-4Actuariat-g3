
package tn.esprit.entreprise.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import tn.esprit.entreprise.entity.Partner;
import tn.esprit.entreprise.repository.PartnerRepository;
import tn.esprit.entreprise.service.CompanyService;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/partners")
public class PartnerController {

    private final PartnerRepository repository;
    private final CompanyService companyService;

    public PartnerController(
            PartnerRepository repository,
            CompanyService companyService) {
        this.repository = repository;
        this.companyService = companyService;
    }

    // Créer un partenaire
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Partner create(@Valid @RequestBody PartnerRequest request) {

        companyService.findById(request.companyId());

        Partner partner = new Partner(
                request.companyId(),
                request.name(),
                request.email(),
                request.phone(),
                request.city(),
                request.type()
        );

        return repository.save(partner);
    }

    // Récupérer tous les partenaires d'une entreprise
    // Filtrage facultatif par type
    @GetMapping
    public List<Partner> findAll(
            @RequestParam UUID companyId,
            @RequestParam(required = false) Partner.Type type) {

        companyService.findById(companyId);

        if (type != null) {
            return repository.findByCompanyIdAndType(companyId, type);
        }

        return repository.findByCompanyId(companyId);
    }

    // Récupérer un partenaire par son ID
    @GetMapping("/{id}")
    public Partner findById(@PathVariable UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Partenaire introuvable"));
    }

    // Modifier un partenaire
    @PutMapping("/{id}")
    public Partner update(
            @PathVariable UUID id,
            @Valid @RequestBody PartnerUpdateRequest request) {

        Partner partner = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Partenaire introuvable"));

        partner.update(
                request.name(),
                request.email(),
                request.phone(),
                request.city(),
                request.type(),
                request.status()
        );

        return repository.save(partner);
    }

    // DTO de création
    public record PartnerRequest(
            @NotNull UUID companyId,
            @NotBlank @Size(max = 150) String name,
            @Email @Size(max = 150) String email,
            @Size(max = 30) String phone,
            @Size(max = 100) String city,
            @NotNull Partner.Type type
    ) {
    }

    // DTO de modification
    public record PartnerUpdateRequest(
            @NotBlank @Size(max = 150) String name,
            @Email @Size(max = 150) String email,
            @Size(max = 30) String phone,
            @Size(max = 100) String city,
            @NotNull Partner.Type type,
            @NotNull Partner.Status status
    ) {
    }
}
