package tn.esprit.risques.Controller;

import org.springframework.web.bind.annotation.*;
import tn.esprit.risques.Services.RiskAlertService;
import tn.esprit.risques.dto.ResolveRequest;
import tn.esprit.risques.entity.RiskAlert;
import tn.esprit.risques.entity.RiskStatus;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/risks")
public class RiskController {

    private final RiskAlertService service;

    public RiskController(RiskAlertService service) { this.service = service; }

    @GetMapping
    public List<RiskAlert> list(@RequestParam(required = false) UUID companyId,
                                @RequestParam(required = false) RiskStatus status) {
        return service.list(companyId, status);
    }

    @GetMapping("/{id}")
    public RiskAlert get(@PathVariable Long id) { return service.get(id); }

    @PostMapping("/{id}/take-charge")
    public RiskAlert takeCharge(@PathVariable Long id,
                                @RequestParam(defaultValue = "risk-manager") String user) {
        return service.takeCharge(id, user);
    }

    @PostMapping("/{id}/resolve")
    public RiskAlert resolve(@PathVariable Long id, @RequestBody ResolveRequest body) {
        return service.resolve(id, body.comment(),
                body.resolvedBy() != null ? body.resolvedBy() : "risk-manager");
    }
}