package tn.esprit.risques.feignClient;
import tn.esprit.risques.dto.Entreprise;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "ENTREPRISE")
public interface EntrepriseClient {
    @GetMapping("/api/companies/{id}")
    Entreprise findById(@PathVariable("id") Long id);
}