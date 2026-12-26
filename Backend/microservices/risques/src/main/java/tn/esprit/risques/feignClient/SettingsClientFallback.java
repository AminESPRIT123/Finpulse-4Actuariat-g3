package tn.esprit.risques.feignClient;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;
import tn.esprit.risques.dto.CompanySettings;
import tn.esprit.risques.exception.ServiceUnavailableException;
import java.util.UUID;

@Component
public class SettingsClientFallback implements FallbackFactory<SettingsClient> {

    private static final Logger log = LoggerFactory.getLogger(SettingsClientFallback.class);

    @Override
    public SettingsClient create(Throwable cause) {
        return new SettingsClient() {
            @Override
            public CompanySettings getSettings(UUID companyId) {
                log.warn("Entreprise indisponible, fallback : {}", cause.toString());
                throw new ServiceUnavailableException("Entreprise indisponible", cause);
            }
        };
    }
}