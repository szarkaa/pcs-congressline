package hu.congressline.pcs.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.function.BooleanSupplier;

import hu.congressline.pcs.config.ApplicationProperties;
import hu.congressline.pcs.service.dto.ProviderHealthDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
@Service
public class ProviderHealthService {
    private final ApplicationProperties properties;
    private final NavOnlineService navOnlineService;
    private final OnlinePaymentService onlinePaymentService;

    @SuppressWarnings("MissingJavadocMethod")
    public List<ProviderHealthDTO> checkAll() {
        return List.of(
            new ProviderHealthDTO("NAV", safeCheck(navOnlineService::checkHealth)),
            new ProviderHealthDTO("KH", safeCheck(onlinePaymentService::checkHealth)),
            new ProviderHealthDTO("STRIPE", checkStripeStatus())
        );
    }

    @SuppressWarnings("IllegalCatch")
    private boolean safeCheck(BooleanSupplier check) {
        try {
            return check.getAsBoolean();
        } catch (Exception e) {
            log.warn("Provider health check failed", e);
            return false;
        }
    }

    @SuppressWarnings("IllegalCatch")
    private boolean checkStripeStatus() {
        try {
            RestTemplate restTemplate = new RestTemplate();
            String response = restTemplate.getForObject(properties.getPayment().getHealth().getStripe(), String.class);
            JsonNode indicator = new ObjectMapper().readTree(response).path("status").path("indicator");
            return "none".equals(indicator.asText());
        } catch (Exception e) {
            log.warn("Stripe health check failed", e);
            return false;
        }
    }
}
