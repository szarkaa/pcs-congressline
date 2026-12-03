package hu.congressline.pcs.security;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import hu.congressline.pcs.config.Constants;

import static org.assertj.core.api.Assertions.assertThat;

class SpringSecurityAuditorAwareTest {

    private static final String LOGIN = "jdoe";

    private final SpringSecurityAuditorAware auditorAware = new SpringSecurityAuditorAware();

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void getCurrentAuditor_whenAuthenticated_returnsCurrentUserLogin() {
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken(LOGIN, "password", AuthoritiesConstants.USER));

        assertThat(auditorAware.getCurrentAuditor()).contains(LOGIN);
    }

    @Test
    void getCurrentAuditor_whenNotAuthenticated_fallsBackToSystem() {
        assertThat(auditorAware.getCurrentAuditor()).contains(Constants.SYSTEM);
    }
}
