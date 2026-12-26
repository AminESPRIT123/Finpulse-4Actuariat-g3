
package tn.esprit.entreprise.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import tn.esprit.entreprise.entity.CompanySettings;
import tn.esprit.entreprise.repository.CompanySettingsRepository;
import tn.esprit.entreprise.service.CompanyService;

import java.math.BigDecimal;
import java.util.UUID;

@RestController
@RequestMapping("/api/companies/{id}/settings")
public class CompanySettingsController {

    private final CompanySettingsRepository repository;
    private final CompanyService companyService;

    public CompanySettingsController(
            CompanySettingsRepository repository,
            CompanyService companyService) {

        this.repository = repository;
        this.companyService = companyService;
    }

    @GetMapping
    public CompanySettings getSettings(@PathVariable("id") UUID id) {

        companyService.findById(id);

        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Paramètres non configurés pour cette entreprise"
                ));
    }

    @PutMapping
    public CompanySettings saveSettings(
            @PathVariable("id") UUID id,
            @Valid @RequestBody SettingsRequest request) {

        companyService.findById(id);

        CompanySettings settings = repository.findById(id)
                .orElseGet(() -> new CompanySettings(id));

        settings.update(
                request.minCashThreshold(),
                request.concentrationPercent(),
                request.maxOutflowPerPeriod()
        );

        return repository.saveAndFlush(settings);
    }

    public record SettingsRequest(

            @NotNull
            @PositiveOrZero
            @Digits(integer = 15, fraction = 3)
            BigDecimal minCashThreshold,

            @NotNull
            @PositiveOrZero
            @DecimalMax("100")
            @Digits(integer = 3, fraction = 2)
            BigDecimal concentrationPercent,

            @NotNull
            @PositiveOrZero
            @Digits(integer = 15, fraction = 3)
            BigDecimal maxOutflowPerPeriod

    ) {
    }
}
