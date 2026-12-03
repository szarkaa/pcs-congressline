package hu.congressline.pcs.security;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;
import java.util.Set;

import hu.congressline.pcs.domain.Authority;
import hu.congressline.pcs.domain.User;
import hu.congressline.pcs.repository.UserRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserDetailsServiceTest {

    private static final String LOGIN = "JDoe";
    private static final String LOWERCASE_LOGIN = "jdoe";
    private static final String PASSWORD_HASH = "hashed-password";

    @Mock
    private UserRepository userRepository;

    @Test
    void loadUserByUsername_lowercasesLoginBeforeLookup() {
        User user = activatedUser();
        when(userRepository.findOneByLogin(LOWERCASE_LOGIN)).thenReturn(Optional.of(user));

        UserDetails result = new UserDetailsService(userRepository).loadUserByUsername(LOGIN);

        assertThat(result.getUsername()).isEqualTo(LOWERCASE_LOGIN);
    }

    @Test
    void loadUserByUsername_mapsPasswordAndAuthorities() {
        User user = activatedUser();
        user.setAuthorities(Set.of(authority(AuthoritiesConstants.ADMIN)));
        when(userRepository.findOneByLogin(LOWERCASE_LOGIN)).thenReturn(Optional.of(user));

        UserDetails result = new UserDetailsService(userRepository).loadUserByUsername(LOGIN);

        assertThat(result.getPassword()).isEqualTo(PASSWORD_HASH);
        assertThat(result.getAuthorities()).extracting("authority").containsExactly(AuthoritiesConstants.ADMIN);
    }

    @Test
    void loadUserByUsername_whenNotActivated_throwsUserNotActivatedException() {
        User user = activatedUser();
        user.setActivated(false);
        when(userRepository.findOneByLogin(LOWERCASE_LOGIN)).thenReturn(Optional.of(user));

        UserDetailsService userDetailsService = new UserDetailsService(userRepository);
        assertThrows(UserNotActivatedException.class, () -> userDetailsService.loadUserByUsername(LOGIN));
    }

    @Test
    void loadUserByUsername_whenNotFound_throwsUsernameNotFoundException() {
        when(userRepository.findOneByLogin(LOWERCASE_LOGIN)).thenReturn(Optional.empty());

        UserDetailsService userDetailsService = new UserDetailsService(userRepository);
        assertThrows(UsernameNotFoundException.class, () -> userDetailsService.loadUserByUsername(LOGIN));
    }

    private User activatedUser() {
        User user = new User();
        user.setLogin(LOWERCASE_LOGIN);
        user.setPassword(PASSWORD_HASH);
        user.setActivated(true);
        return user;
    }

    private Authority authority(String name) {
        Authority authority = new Authority();
        authority.setName(name);
        return authority;
    }
}
