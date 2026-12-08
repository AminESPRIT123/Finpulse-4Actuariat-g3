package tn.esprit.risques.feignClient;
import tn.esprit.risques.dto.Facture;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.UUID;

@FeignClient(name = "FACTURATION")
public interface FacturationClient {
    @GetMapping("/api/invoices/{id}")
    Facture findById(@PathVariable("id") UUID id);
}