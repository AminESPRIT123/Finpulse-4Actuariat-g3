package tn.esprit.risques.feignClient;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import tn.esprit.risques.dto.Facture;

import java.util.List;
import java.util.UUID;

@FeignClient(name = "facturation", contextId = "invoiceClient",
        fallbackFactory = InvoiceClientFallback.class)
public interface InvoiceClient {

    @GetMapping("/api/invoices/overdue")
    List<Facture> findOverdue(@RequestParam("companyId") UUID companyId);
}