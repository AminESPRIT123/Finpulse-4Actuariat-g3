
package tn.esprit.risques.feignClient;

import tn.esprit.risques.dto.Entreprise;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.UUID;

@FeignClient(name = "entreprise", contextId = "entrepriseClient")
public interface EntrepriseClient {

    @GetMapping("/api/companies/{id}")
    Entreprise findById(@PathVariable("id") UUID id);
}
