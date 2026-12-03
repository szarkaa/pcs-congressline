package hu.congressline.pcs.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.rememberme.CookieTheftException;
import org.springframework.security.web.authentication.rememberme.InvalidCookieException;
import org.springframework.security.web.authentication.rememberme.RememberMeAuthenticationException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import hu.congressline.pcs.config.PcsProperties;
import hu.congressline.pcs.domain.PersistentToken;
import hu.congressline.pcs.repository.PersistentTokenRepository;
import hu.congressline.pcs.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PersistentTokenRememberMeServicesTest {

    private static final String SERIES = "series-1";
    private static final String TOKEN_VALUE = "token-value";
    private static final String LOGIN = "jdoe";
    private static final String PASSWORD_PLACEHOLDER = "n/a";

    @Mock
    private PersistentTokenRepository persistentTokenRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private org.springframework.security.core.userdetails.UserDetailsService userDetailsService;
    @Mock
    private HttpServletRequest request;
    @Mock
    private HttpServletResponse response;

    private PersistentTokenRememberMeServices service;

    @BeforeEach
    void setUp() {
        PcsProperties properties = new PcsProperties();
        properties.getSecurity().getRememberMe().setKey("test-remember-me-key");
        service = new PersistentTokenRememberMeServices(properties, userDetailsService, persistentTokenRepository, userRepository);
        when(request.getRemoteAddr()).thenReturn("127.0.0.1");
        when(request.getHeader("User-Agent")).thenReturn("test-agent");
        when(request.getContextPath()).thenReturn("");
    }

    private PersistentToken validToken() {
        PersistentToken token = new PersistentToken();
        token.setSeries(SERIES);
        token.setTokenValue(TOKEN_VALUE);
        token.setTokenDate(LocalDate.now());
        hu.congressline.pcs.domain.User user = new hu.congressline.pcs.domain.User();
        user.setLogin(LOGIN);
        token.setUser(user);
        return token;
    }

    @Test
    void processAutoLoginCookie_whenWrongNumberOfTokens_throwsInvalidCookieException() {
        assertThrows(InvalidCookieException.class, () -> service.processAutoLoginCookie(new String[] {SERIES}, request, response));
    }

    @Test
    void processAutoLoginCookie_whenSeriesNotFound_throwsRememberMeAuthenticationException() {
        when(persistentTokenRepository.findById(SERIES)).thenReturn(Optional.empty());

        assertThrows(RememberMeAuthenticationException.class,
            () -> service.processAutoLoginCookie(new String[] {SERIES, TOKEN_VALUE}, request, response));
    }

    @Test
    void processAutoLoginCookie_whenTokenValueMismatch_throwsCookieTheftExceptionAndDeletesToken() {
        PersistentToken token = validToken();
        token.setTokenValue("a-different-value");
        when(persistentTokenRepository.findById(SERIES)).thenReturn(Optional.of(token));

        assertThrows(CookieTheftException.class, () -> service.processAutoLoginCookie(new String[] {SERIES, TOKEN_VALUE}, request, response));
        verify(persistentTokenRepository).deleteById(SERIES);
    }

    @Test
    void processAutoLoginCookie_whenTokenExpired_throwsRememberMeAuthenticationExceptionAndDeletesToken() {
        PersistentToken token = validToken();
        token.setTokenDate(LocalDate.now().minusDays(32));
        when(persistentTokenRepository.findById(SERIES)).thenReturn(Optional.of(token));

        assertThrows(RememberMeAuthenticationException.class,
            () -> service.processAutoLoginCookie(new String[] {SERIES, TOKEN_VALUE}, request, response));
        verify(persistentTokenRepository).deleteById(SERIES);
    }

    @Test
    void processAutoLoginCookie_whenValid_refreshesTokenAddsCookieAndLoadsUserDetails() {
        when(persistentTokenRepository.findById(SERIES)).thenReturn(Optional.of(validToken()));
        UserDetails expectedUserDetails = new User(LOGIN, PASSWORD_PLACEHOLDER, List.of());
        when(userDetailsService.loadUserByUsername(LOGIN)).thenReturn(expectedUserDetails);

        UserDetails result = service.processAutoLoginCookie(new String[] {SERIES, TOKEN_VALUE}, request, response);

        assertThat(result).isEqualTo(expectedUserDetails);
        verify(persistentTokenRepository).saveAndFlush(any(PersistentToken.class));
        verify(response).addCookie(any());
    }

    @Test
    void processAutoLoginCookie_whenCalledTwiceWithSameTokens_secondCallUsesCacheAndSkipsDbLookup() {
        when(persistentTokenRepository.findById(SERIES)).thenReturn(Optional.of(validToken()));
        when(userDetailsService.loadUserByUsername(LOGIN)).thenReturn(new User(LOGIN, PASSWORD_PLACEHOLDER, List.of()));
        String[] cookieTokens = {SERIES, TOKEN_VALUE};

        service.processAutoLoginCookie(cookieTokens, request, response);
        service.processAutoLoginCookie(cookieTokens, request, response);

        verify(persistentTokenRepository, times(1)).findById(SERIES);
    }

    @Test
    void onLoginSuccess_whenUserFound_savesNewTokenAndAddsCookie() {
        hu.congressline.pcs.domain.User user = new hu.congressline.pcs.domain.User();
        user.setLogin(LOGIN);
        when(userRepository.findOneByLogin(LOGIN)).thenReturn(Optional.of(user));
        Authentication authentication = new UsernamePasswordAuthenticationToken(LOGIN, PASSWORD_PLACEHOLDER);

        service.onLoginSuccess(request, response, authentication);

        verify(persistentTokenRepository).saveAndFlush(any(PersistentToken.class));
        verify(response).addCookie(any());
    }

    @Test
    void onLoginSuccess_whenUserNotFound_throwsUsernameNotFoundException() {
        when(userRepository.findOneByLogin(LOGIN)).thenReturn(Optional.empty());
        Authentication authentication = new UsernamePasswordAuthenticationToken(LOGIN, PASSWORD_PLACEHOLDER);

        assertThrows(UsernameNotFoundException.class, () -> service.onLoginSuccess(request, response, authentication));
    }

    @Test
    void onLoginSuccess_whenSaveFails_doesNotPropagateExceptionOrAddCookie() {
        hu.congressline.pcs.domain.User user = new hu.congressline.pcs.domain.User();
        user.setLogin(LOGIN);
        when(userRepository.findOneByLogin(LOGIN)).thenReturn(Optional.of(user));
        when(persistentTokenRepository.saveAndFlush(any())).thenThrow(new DataAccessResourceFailureException("db down"));
        Authentication authentication = new UsernamePasswordAuthenticationToken(LOGIN, PASSWORD_PLACEHOLDER);

        service.onLoginSuccess(request, response, authentication);

        verify(response, never()).addCookie(any());
    }

    @Test
    void logout_whenNoRememberMeCookiePresent_doesNotAttemptToDeleteAnyToken() {
        when(request.getCookies()).thenReturn(null);
        Authentication authentication = new UsernamePasswordAuthenticationToken(LOGIN, PASSWORD_PLACEHOLDER);

        service.logout(request, response, authentication);

        verify(persistentTokenRepository, never()).deleteById(any());
    }
}
