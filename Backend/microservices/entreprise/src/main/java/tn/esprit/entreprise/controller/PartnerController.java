package tn.esprit.entreprise.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.entreprise.entity.Partner;
import tn.esprit.entreprise.repository.PartnerRepository;
import tn.esprit.entreprise.service.CompanyService;

import java.util.UUID;

@RestController
@RequestMapping("/api/partners")
public class PartnerController {

    private final PartnerRepository repository;
    private final CompanyService companyService;

    public PartnerController(PartnerRepository repository, CompanyService companyService) {
        this.repository = repository;
        this.companyService = companyService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Partner create(@Valid @RequestBody PartnerRequest request) {
        companyService.findById(request.companyId());

        Partner partner = new Partner(
                request.companyId(), request.name(), request.type());
        return repository.save(partner);
    }

    @GetMapping("/{id}")
    public Partner findById(@PathVariable("id") UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Partenaire introuvable"));
    }

    public record PartnerRequest(
            @NotNull UUID companyId,
            @NotBlank @Size(max = 150) String name,
            @NotNull Partner.Type type
    ) {
    }
}