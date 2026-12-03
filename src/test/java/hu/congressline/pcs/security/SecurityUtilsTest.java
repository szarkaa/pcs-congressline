package hu.congressline.pcs.security;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class SecurityUtilsTest {

    private static final String LOGIN = "jdoe";
    private static final String PASSWORD = "password";

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void getCurrentUserLogin_whenPrincipalIsUserDetails_returnsUsername() {
        User principal = new User(LOGIN, PASSWORD, List.of(new SimpleGrantedAuthority(AuthoritiesConstants.USER)));
        SecurityContextHolder.getContext().setAuthentication(
            new UsernamePasswordAuthenticationToken(principal, principal.getPassword(), principal.getAuthorities()));

        Optional<String> login = SecurityUtils.getCurrentUserLogin();

        assertThat(login).contains(LOGIN);
    }

    @Test
    void getCurrentUserLogin_whenPrincipalIsString_returnsIt() {
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken(LOGIN, PASSWORD));

        Optional<String> login = SecurityUtils.getCurrentUserLogin();

        assertThat(login).contains(LOGIN);
    }

    @Test
    void getCurrentUserLogin_whenNoAuthentication_returnsEmpty() {
        assertThat(SecurityUtils.getCurrentUserLogin()).isEmpty();
    }

    @Test
    void isAuthenticated_whenAnonymous_returnsFalse() {
        SecurityContextHolder.getContext().setAuthentication(
            new TestingAuthenticationToken(LOGIN, PASSWORD, AuthoritiesConstants.ANONYMOUS));

        assertThat(SecurityUtils.isAuthenticated()).isFalse();
    }

    @Test
    void isAuthenticated_whenRealUser_returnsTrue() {
        SecurityContextHolder.getContext().setAuthentication(
            new TestingAuthenticationToken(LOGIN, PASSWORD, AuthoritiesConstants.USER));

        assertThat(SecurityUtils.isAuthenticated()).isTrue();
    }

    @Test
    void isAuthenticated_whenNoAuthentication_returnsFalse() {
        assertThat(SecurityUtils.isAuthenticated()).isFalse();
    }

    @Test
    void hasCurrentUserAnyOfAuthorities_whenMatches_returnsTrue() {
        SecurityContextHolder.getContext().setAuthentication(
            new TestingAuthenticationToken(LOGIN, PASSWORD, AuthoritiesConstants.ADMIN));

        assertThat(SecurityUtils.hasCurrentUserAnyOfAuthorities(AuthoritiesConstants.USER, AuthoritiesConstants.ADMIN)).isTrue();
    }

    @Test
    void hasCurrentUserAnyOfAuthorities_whenNoneMatch_returnsFalse() {
        SecurityContextHolder.getContext().setAuthentication(
            new TestingAuthenticationToken(LOGIN, PASSWORD, AuthoritiesConstants.USER));

        assertThat(SecurityUtils.hasCurrentUserAnyOfAuthorities(AuthoritiesConstants.ADMIN)).isFalse();
    }

    @Test
    void hasCurrentUserNoneOfAuthorities_whenNoneMatch_returnsTrue() {
        SecurityContextHolder.getContext().setAuthentication(
            new TestingAuthenticationToken(LOGIN, PASSWORD, AuthoritiesConstants.USER));

        assertThat(SecurityUtils.hasCurrentUserNoneOfAuthorities(AuthoritiesConstants.ADMIN)).isTrue();
    }

    @Test
    void hasCurrentUserThisAuthority_whenMatches_returnsTrue() {
        SecurityContextHolder.getContext().setAuthentication(
            new TestingAuthenticationToken(LOGIN, PASSWORD, AuthoritiesConstants.ADMIN));

        assertThat(SecurityUtils.hasCurrentUserThisAuthority(AuthoritiesConstants.ADMIN)).isTrue();
    }
}
