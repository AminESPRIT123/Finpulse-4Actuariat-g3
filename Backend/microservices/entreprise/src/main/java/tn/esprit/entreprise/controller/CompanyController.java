
package tn.esprit.entreprise.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import tn.esprit.entreprise.dto.CompanyRequest;
import tn.esprit.entreprise.entity.Company;
import tn.esprit.entreprise.service.CompanyService;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/companies")
public class CompanyController {

    private final CompanyService service;

    public CompanyController(CompanyService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Company create(@Valid @RequestBody CompanyRequest request) {
        return service.create(request);
    }

    @GetMapping
    public List<Company> findAll(
            HttpServletRequest request,
            HttpServletResponse response) {

        response.setIntHeader("X-Instance-Port", request.getLocalPort());

        return service.findAll();
    }

    @GetMapping("/{id}")
    public Company findById(@PathVariable UUID id) {
        return service.findById(id);
    }

    @PutMapping("/{id}")
    public Company update(
            @PathVariable UUID id,
            @Valid @RequestBody CompanyRequest request) {

        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        service.delete(id);
    }
}
