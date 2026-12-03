package hu.congressline.pcs.service.pdf;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.context.MessageSource;

import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ConfirmationPdfHeaderFooterTextContextTest {

    private static final String DEFAULT_EMAIL = "info@congressline.hu";
    private static final String CONTACT_EMAIL = "jane@example.com";
    private static final String DEFAULT_EMAIL_KEY = "confirmation.pdf.footer.contact.defaultEmail";

    @Mock
    private MessageSource messageSource;

    @Test
    void constructor_whenContactEmailProvided_usesIt() {
        when(messageSource.getMessage(eq(DEFAULT_EMAIL_KEY), any(), eq(Locale.ENGLISH))).thenReturn(DEFAULT_EMAIL);

        ConfirmationPdfHeaderFooterTextContext textContext = new ConfirmationPdfHeaderFooterTextContext(messageSource, Locale.ENGLISH, CONTACT_EMAIL);

        assertThat(textContext.getContactEmailValue()).isEqualTo(CONTACT_EMAIL);
    }

    @Test
    void constructor_whenContactEmailNull_fallsBackToDefaultEmailMessage() {
        when(messageSource.getMessage(eq(DEFAULT_EMAIL_KEY), any(), eq(Locale.ENGLISH))).thenReturn(DEFAULT_EMAIL);

        ConfirmationPdfHeaderFooterTextContext textContext = new ConfirmationPdfHeaderFooterTextContext(messageSource, Locale.ENGLISH, null);

        assertThat(textContext.getContactEmailValue()).isEqualTo(DEFAULT_EMAIL);
    }
}
