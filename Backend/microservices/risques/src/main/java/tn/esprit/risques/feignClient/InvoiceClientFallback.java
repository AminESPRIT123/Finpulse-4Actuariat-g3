package tn.esprit.risques.feignClient;
import tn.esprit.risques.exception.ServiceUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;
import tn.esprit.risques.dto.Facture;

import java.util.List;
import java.util.UUID;

@Component
public class InvoiceClientFallback implements FallbackFactory<InvoiceClient> {

    private static final Logger log = LoggerFactory.getLogger(InvoiceClientFallback.class);

    @Override
    public InvoiceClient create(Throwable cause) {
        return new InvoiceClient() {
            @Override
            public List<Facture> findOverdue(UUID companyId) {
                log.warn("Facturation indisponible, fallback : {}", cause.toString());
                throw new ServiceUnavailableException("Facturation indisponible", cause);
            }
        };
    }
}