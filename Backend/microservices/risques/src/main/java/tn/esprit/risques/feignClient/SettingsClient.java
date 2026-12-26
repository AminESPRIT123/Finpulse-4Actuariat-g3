package tn.esprit.risques.feignClient;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import tn.esprit.risques.dto.CompanySettings;

import java.util.UUID;

@FeignClient(name = "entreprise", contextId = "settingsClient",
        fallbackFactory = SettingsClientFallback.class)
public interface SettingsClient {

    @GetMapping("/api/companies/{id}/settings")
    CompanySettings getSettings(@PathVariable("id") UUID id);
}