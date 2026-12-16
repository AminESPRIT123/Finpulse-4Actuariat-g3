package tn.esprit.risques.feignClient;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import tn.esprit.risques.dto.Facture;

import java.util.UUID;

@FeignClient(name = "facturation")
public interface FacturationClient {

    @GetMapping("/api/invoices/{id}")
    Facture findById(@PathVariable("id") UUID id);
}