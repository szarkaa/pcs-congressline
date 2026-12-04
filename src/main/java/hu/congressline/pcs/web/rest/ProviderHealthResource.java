package hu.congressline.pcs.web.rest;

import org.springframework.security.access.annotation.Secured;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import hu.congressline.pcs.security.AuthoritiesConstants;
import hu.congressline.pcs.service.ProviderHealthService;
import hu.congressline.pcs.service.dto.ProviderHealthDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("/api/admin")
public class ProviderHealthResource {

    private final ProviderHealthService providerHealthService;

    @SuppressWarnings("MissingJavadocMethod")
    @GetMapping("/provider-health")
    @Secured(AuthoritiesConstants.ADMIN)
    public List<ProviderHealthDTO> checkProviderHealth() {
        log.debug("REST request to check provider health");
        return providerHealthService.checkAll();
    }
}
