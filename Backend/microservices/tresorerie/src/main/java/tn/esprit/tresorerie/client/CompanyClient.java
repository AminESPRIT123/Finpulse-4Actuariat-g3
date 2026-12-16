package tn.esprit.tresorerie.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import tn.esprit.tresorerie.dto.CompanyResponse;

import java.util.UUID;

@FeignClient(name = "entreprise")
public interface CompanyClient {

    @GetMapping("/api/companies/{id}")
    CompanyResponse getCompany(@PathVariable("id") UUID id);
}
