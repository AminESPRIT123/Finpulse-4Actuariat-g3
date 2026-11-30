package tn.esprit.tresorerie.Controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.tresorerie.Services.CashMovementService;
import tn.esprit.tresorerie.dto.CashMovementRequest;
import tn.esprit.tresorerie.dto.CashMovementResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/treasury/transactions")
@RequiredArgsConstructor
public class CashMovementController {

    private final CashMovementService service;
    @Value("${server.port}")
    private String instancePort;

    // POST /api/treasury/transactions -> 201
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CashMovementResponse create(@Valid @RequestBody CashMovementRequest request) {
        return service.create(request);
    }

    // GET /api/treasury/transactions/{id} -> 200 ou 404
    @GetMapping("/{id}")
    public CashMovementResponse getById(@PathVariable UUID id) {
        return service.getById(id);
    }

    // GET /api/treasury/transactions?companyId=&from=&to= -> 200
    @GetMapping
    public ResponseEntity<List<CashMovementResponse>> list(
            @RequestParam UUID companyId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {

        return ResponseEntity.ok()
                .header("X-Instance-Port", instancePort)
                .body(service.list(companyId, from, to));
    }

    // PUT /api/treasury/transactions/{id} -> 200, 404 ou 409
    @PutMapping("/{id}")
    public CashMovementResponse update(@PathVariable UUID id,
                                       @Valid @RequestBody CashMovementRequest request) {
        return service.update(id, request);
    }

    // DELETE /api/treasury/transactions/{id} -> 204, 404 ou 409
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        service.delete(id);
    }
}