package hu.congressline.pcs.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.context.MessageSource;
import org.springframework.mail.javamail.JavaMailSender;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;

import java.math.BigDecimal;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Properties;

import hu.congressline.pcs.config.PcsProperties;
import hu.congressline.pcs.domain.Company;
import hu.congressline.pcs.domain.Congress;
import hu.congressline.pcs.domain.OnlineRegistration;
import hu.congressline.pcs.domain.PaymentRefundTransaction;
import hu.congressline.pcs.domain.PaymentTransaction;
import hu.congressline.pcs.domain.Registration;
import hu.congressline.pcs.domain.User;
import hu.congressline.pcs.service.dto.SendAllConfirmationPdfToEmailDTO;
import hu.congressline.pcs.service.dto.kh.PaymentStatus;
import hu.congressline.pcs.web.rest.vm.ConfirmationTitleType;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class MailServiceTest {

    private static final String DEFAULT_FROM = "noreply@congressline.hu";
    private static final String RENDERED_CONTENT = "rendered content";
    private static final String SUBJECT = "subject";
    private static final String EXPLICIT_FROM = "explicit@from.com";
    private static final String EXPLICIT_FROM_NAME = "Explicit Name";
    private static final String TO_ADDRESS = "to@example.com";
    private static final String CC_ADDRESS = "cc@example.com";
    private static final String CONTENT = "content";
    private static final String LOGIN = "jdoe";
    private static final String EMAIL_ACTIVATION_TITLE_KEY = "email.activation.title";
    private static final String USER_EMAIL = "jdoe@example.com";
    private static final String CURRENCY_HUF = "huf";
    private static final String PAYMENT_STATUS_KEY_PREFIX = "online.payment.notification.email.status.";
    private static final String LAST_NAME = "Doe";
    private static final String FIRST_NAME = "Jane";
    private static final String HUNGARIAN = "hu";
    private static final String NAME_VARIABLE = "name";
    private static final String FULL_NAME_EN_ORDER = "Jane Doe";
    private static final String MEETING_CODE = "CONG-1";
    private static final String NAME_WITH_TITLE_VARIABLE = "nameWithTitle";
    private static final String FILE_NAME = "file";
    private static final String CONFIRMATION_EMAIL_TEMPLATE = "mail/confirmationEmail";
    private static final String NAME1_VARIABLE = "name1";
    private static final String NAME2_VARIABLE = "name2";
    private static final String PRO_FORMA_NOTICE_KEY = "confirmation.pdf.email.proFormaInvoice.notice";
    private static final String CONFIRMATION_NOTICE_KEY = "confirmation.pdf.email.notice";

    @Mock
    private JavaMailSender javaMailSender;
    @Mock
    private MessageSource messageSource;
    @Mock
    private SpringTemplateEngine templateEngine;

    private MailService mailService;

    @BeforeEach
    void setUp() {
        PcsProperties properties = new PcsProperties();
        properties.getMail().setFrom(DEFAULT_FROM);
        properties.getMail().setBaseUrl("https://pcs.example.com");
        mailService = new MailService(properties, javaMailSender, messageSource, templateEngine);

        when(javaMailSender.createMimeMessage()).thenAnswer(invocation -> new MimeMessage(Session.getDefaultInstance(new Properties())));
        when(templateEngine.process(anyString(), any(Context.class))).thenReturn(RENDERED_CONTENT);
        when(messageSource.getMessage(anyString(), any(), any(Locale.class))).thenReturn(SUBJECT);
    }

    private MimeMessage captureSentMessage() {
        ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
        verify(javaMailSender).send(captor.capture());
        return captor.getValue();
    }

    @Test
    void sendEmail_whenFromAndFromNameGiven_usesThemDirectly() throws Exception {
        mailService.sendEmail(EXPLICIT_FROM, EXPLICIT_FROM_NAME, TO_ADDRESS, CC_ADDRESS, SUBJECT, CONTENT, false, false);

        MimeMessage sent = captureSentMessage();
        assertThat(sent.getSubject()).isEqualTo(SUBJECT);
        assertThat(sent.getFrom()[0].toString()).contains(EXPLICIT_FROM).contains(EXPLICIT_FROM_NAME);
        assertThat(sent.getAllRecipients()).extracting(Object::toString).contains(TO_ADDRESS, CC_ADDRESS);
    }

    @Test
    void sendEmail_whenFromAndFromNameNull_fallsBackToDefaults() throws Exception {
        mailService.sendEmail(null, null, TO_ADDRESS, null, SUBJECT, CONTENT, false, false);

        MimeMessage sent = captureSentMessage();
        assertThat(sent.getFrom()[0].toString()).contains(DEFAULT_FROM).contains("Congressline PCS System");
    }

    @Test
    void sendActivationEmail_whenUserHasNoEmail_doesNotSendAnything() {
        User user = new User();
        user.setLogin(LOGIN);
        user.setEmail(null);

        mailService.sendActivationEmail(user);

        verify(templateEngine, never()).process(anyString(), any(Context.class));
        verify(javaMailSender, never()).send(any(MimeMessage.class));
    }

    @Test
    void sendActivationEmail_whenUserHasEmail_rendersCorrectTemplateAndTitleKey() throws Exception {
        User user = activatedUser();

        mailService.sendActivationEmail(user);

        verify(templateEngine).process(eq("mail/activationEmail"), any(Context.class));
        verify(messageSource).getMessage(eq(EMAIL_ACTIVATION_TITLE_KEY), any(), any(Locale.class));
        MimeMessage sent = captureSentMessage();
        assertThat(sent.getAllRecipients()).extracting(Object::toString).contains(user.getEmail());
    }

    @Test
    void sendCreationEmail_rendersCreationTemplateWithActivationTitleKey() {
        mailService.sendCreationEmail(activatedUser());

        verify(templateEngine).process(eq("mail/creationEmail"), any(Context.class));
        verify(messageSource).getMessage(eq(EMAIL_ACTIVATION_TITLE_KEY), any(), any(Locale.class));
    }

    @Test
    void sendPasswordResetMail_rendersResetTemplateWithResetTitleKey() {
        mailService.sendPasswordResetMail(activatedUser());

        verify(templateEngine).process(eq("mail/passwordResetEmail"), any(Context.class));
        verify(messageSource).getMessage(eq("email.reset.title"), any(), any(Locale.class));
    }

    private User activatedUser() {
        User user = new User();
        user.setLogin(LOGIN);
        user.setEmail(USER_EMAIL);
        user.setLangKey("en");
        return user;
    }

    @Test
    void sendOnlinePaymentNotificationEmail_whenWaitingForSettlement_usesSuccessfulStatusKey() {
        OnlineRegistration onlineReg = baseOnlineRegistration();
        onlineReg.setPaymentTrxStatus(PaymentStatus.PAYMENT_WAITING_FOR_SETTLEMENT.toString());

        mailService.sendOnlinePaymentNotificationEmail(TO_ADDRESS, onlineReg, BigDecimal.TEN, CURRENCY_HUF, new Company(), Locale.ENGLISH);

        verify(messageSource).getMessage(eq("online.payment.notification.email.successful"), any(), eq(Locale.ENGLISH));
        verify(messageSource).getMessage(eq(PAYMENT_STATUS_KEY_PREFIX + onlineReg.getPaymentTrxStatus()), any(), eq(Locale.ENGLISH));
    }

    @Test
    void sendOnlinePaymentNotificationEmail_whenNotWaitingForSettlement_usesUnsuccessfulStatusKey() {
        OnlineRegistration onlineReg = baseOnlineRegistration();
        onlineReg.setPaymentTrxStatus(PaymentStatus.PAYMENT_CANCELLED.toString());

        mailService.sendOnlinePaymentNotificationEmail(TO_ADDRESS, onlineReg, BigDecimal.TEN, CURRENCY_HUF, new Company(), Locale.ENGLISH);

        verify(messageSource).getMessage(eq("online.payment.notification.email.unsuccessful"), any(), eq(Locale.ENGLISH));
    }

    @Test
    void sendOnlinePaymentNotificationEmail_whenDeniedWithSessionExpiredResultCode_appendsSessionExpiredSuffix() {
        OnlineRegistration onlineReg = baseOnlineRegistration();
        onlineReg.setPaymentTrxStatus(PaymentStatus.PAYMENT_DENIED.toString());
        onlineReg.setPaymentTrxResultCode("130");

        mailService.sendOnlinePaymentNotificationEmail(TO_ADDRESS, onlineReg, BigDecimal.TEN, CURRENCY_HUF, new Company(), Locale.ENGLISH);

        verify(messageSource).getMessage(eq(PAYMENT_STATUS_KEY_PREFIX + PaymentStatus.PAYMENT_DENIED + "_SESSION_EXPIRED"), any(), eq(Locale.ENGLISH));
    }

    @Test
    void sendOnlinePaymentNotificationEmail_whenDeniedWithOtherResultCode_appendsErrorSuffix() {
        OnlineRegistration onlineReg = baseOnlineRegistration();
        onlineReg.setPaymentTrxStatus(PaymentStatus.PAYMENT_DENIED.toString());
        onlineReg.setPaymentTrxResultCode("999");

        mailService.sendOnlinePaymentNotificationEmail(TO_ADDRESS, onlineReg, BigDecimal.TEN, CURRENCY_HUF, new Company(), Locale.ENGLISH);

        verify(messageSource).getMessage(eq(PAYMENT_STATUS_KEY_PREFIX + PaymentStatus.PAYMENT_DENIED + "_ERROR"), any(), eq(Locale.ENGLISH));
    }

    @Test
    void sendOnlinePaymentNotificationEmail_whenHungarianLocale_putsLastNameBeforeFirstName() {
        OnlineRegistration onlineReg = baseOnlineRegistration();
        onlineReg.setLastName(LAST_NAME);
        onlineReg.setFirstName(FIRST_NAME);
        onlineReg.setPaymentTrxStatus(PaymentStatus.PAYMENT_CANCELLED.toString());
        ArgumentCaptor<Context> contextCaptor = ArgumentCaptor.forClass(Context.class);

        mailService.sendOnlinePaymentNotificationEmail(TO_ADDRESS, onlineReg, BigDecimal.TEN, CURRENCY_HUF, new Company(), Locale.forLanguageTag(HUNGARIAN));

        verify(templateEngine).process(anyString(), contextCaptor.capture());
        assertThat(contextCaptor.getValue().getVariable(NAME_VARIABLE)).isEqualTo("Doe Jane");
    }

    @Test
    void sendOnlinePaymentNotificationEmail_whenNonHungarianLocale_putsFirstNameBeforeLastName() {
        OnlineRegistration onlineReg = baseOnlineRegistration();
        onlineReg.setLastName(LAST_NAME);
        onlineReg.setFirstName(FIRST_NAME);
        onlineReg.setPaymentTrxStatus(PaymentStatus.PAYMENT_CANCELLED.toString());
        ArgumentCaptor<Context> contextCaptor = ArgumentCaptor.forClass(Context.class);

        mailService.sendOnlinePaymentNotificationEmail(TO_ADDRESS, onlineReg, BigDecimal.TEN, CURRENCY_HUF, new Company(), Locale.ENGLISH);

        verify(templateEngine).process(anyString(), contextCaptor.capture());
        assertThat(contextCaptor.getValue().getVariable(NAME_VARIABLE)).isEqualTo(FULL_NAME_EN_ORDER);
    }

    private OnlineRegistration baseOnlineRegistration() {
        OnlineRegistration onlineReg = new OnlineRegistration();
        onlineReg.setEmail(USER_EMAIL);
        onlineReg.setPaymentTrxId("trx-1");
        onlineReg.setPaymentTrxAuthCode("auth-1");
        onlineReg.setPaymentTrxDate(ZonedDateTime.now());
        Congress congress = new Congress();
        congress.setMeetingCode(MEETING_CODE);
        onlineReg.setCongress(congress);
        return onlineReg;
    }

    @Test
    void sendOnlinePaymentRefundNotificationEmail_whenNamesBlank_fallsBackToEmptyStrings() {
        PaymentTransaction trx = new PaymentTransaction();
        trx.setLastName(null);
        trx.setFirstName(null);
        trx.setTitle(null);
        Congress congress = new Congress();
        congress.setMeetingCode(MEETING_CODE);
        trx.setCongress(congress);
        PaymentRefundTransaction refundTrx = new PaymentRefundTransaction();
        refundTrx.setPaymentTrxDate(ZonedDateTime.now());
        refundTrx.setAmount(BigDecimal.TEN);
        refundTrx.setCurrency(CURRENCY_HUF);
        ArgumentCaptor<Context> contextCaptor = ArgumentCaptor.forClass(Context.class);

        mailService.sendOnlinePaymentRefundNotificationEmail(TO_ADDRESS, trx, refundTrx, new Company(), Locale.ENGLISH);

        verify(templateEngine).process(anyString(), contextCaptor.capture());
        assertThat(contextCaptor.getValue().getVariable(NAME_VARIABLE)).isEqualTo("");
        assertThat(contextCaptor.getValue().getVariable(NAME_WITH_TITLE_VARIABLE)).isEqualTo("");
    }

    @Test
    void sendOnlinePaymentRefundNotificationEmail_whenNamesPresent_buildsNameWithTitle() {
        PaymentTransaction trx = new PaymentTransaction();
        trx.setTitle("Dr.");
        trx.setLastName(LAST_NAME);
        trx.setFirstName(FIRST_NAME);
        Congress congress = new Congress();
        congress.setMeetingCode(MEETING_CODE);
        trx.setCongress(congress);
        PaymentRefundTransaction refundTrx = new PaymentRefundTransaction();
        refundTrx.setPaymentTrxDate(ZonedDateTime.now());
        refundTrx.setAmount(BigDecimal.TEN);
        refundTrx.setCurrency(CURRENCY_HUF);
        ArgumentCaptor<Context> contextCaptor = ArgumentCaptor.forClass(Context.class);

        mailService.sendOnlinePaymentRefundNotificationEmail(TO_ADDRESS, trx, refundTrx, new Company(), Locale.ENGLISH);

        verify(templateEngine).process(anyString(), contextCaptor.capture());
        assertThat(contextCaptor.getValue().getVariable(NAME_WITH_TITLE_VARIABLE)).isEqualTo("Dr. Jane Doe");
    }

    @Test
    void sendConfirmationPdfEmail_whenProFormaInvoice_usesProFormaMessageKeys() {
        Registration registration = registrationWithCongress();

        mailService.sendConfirmationPdfEmail(null, TO_ADDRESS, null, FILE_NAME, ConfirmationTitleType.PRO_FORMA_INVOICE,
            Locale.ENGLISH, registration, new byte[0]);

        verify(messageSource, times(2)).getMessage(eq("confirmation.pdf.email.subject.proFormaInvoice"), any(), eq(Locale.ENGLISH));
        verify(messageSource).getMessage(eq("confirmation.pdf.email.proFormaInvoice.content"), any(), eq(Locale.ENGLISH));
        verify(messageSource).getMessage(eq(PRO_FORMA_NOTICE_KEY), any(), eq(Locale.ENGLISH));
        verify(messageSource, never()).getMessage(eq(CONFIRMATION_NOTICE_KEY), any(), any(Locale.class));
    }

    @Test
    void sendConfirmationPdfEmail_whenConfirmation_usesConfirmationMessageKeys() {
        Registration registration = registrationWithCongress();

        mailService.sendConfirmationPdfEmail(null, TO_ADDRESS, null, FILE_NAME, ConfirmationTitleType.CONFIRMATION,
            Locale.ENGLISH, registration, new byte[0]);

        verify(messageSource, times(2)).getMessage(eq("confirmation.pdf.email.subject.confirmation"), any(), eq(Locale.ENGLISH));
        verify(messageSource).getMessage(eq("confirmation.pdf.email.content.confirmation"), any(), eq(Locale.ENGLISH));
        verify(messageSource).getMessage(eq(CONFIRMATION_NOTICE_KEY), any(), eq(Locale.ENGLISH));
        verify(messageSource, never()).getMessage(eq(PRO_FORMA_NOTICE_KEY), any(), any(Locale.class));
    }

    @Test
    void sendConfirmationPdfEmail_whenHungarianLocale_swapsNameOrder() {
        Registration registration = registrationWithCongress();
        registration.setLastName(LAST_NAME);
        registration.setFirstName(FIRST_NAME);
        ArgumentCaptor<Context> contextCaptor = ArgumentCaptor.forClass(Context.class);

        mailService.sendConfirmationPdfEmail(null, TO_ADDRESS, null, FILE_NAME, ConfirmationTitleType.CONFIRMATION,
            Locale.forLanguageTag(HUNGARIAN), registration, new byte[0]);

        verify(templateEngine).process(eq(CONFIRMATION_EMAIL_TEMPLATE), contextCaptor.capture());
        assertThat(contextCaptor.getValue().getVariable(NAME1_VARIABLE)).isEqualTo(LAST_NAME);
        assertThat(contextCaptor.getValue().getVariable(NAME2_VARIABLE)).isEqualTo(FIRST_NAME);
    }

    @Test
    void sendConfirmationPdfEmail_whenNonHungarianLocale_usesFirstNameAsName1() {
        Registration registration = registrationWithCongress();
        registration.setLastName(LAST_NAME);
        registration.setFirstName(FIRST_NAME);
        ArgumentCaptor<Context> contextCaptor = ArgumentCaptor.forClass(Context.class);

        mailService.sendConfirmationPdfEmail(null, TO_ADDRESS, null, FILE_NAME, ConfirmationTitleType.CONFIRMATION,
            Locale.ENGLISH, registration, new byte[0]);

        verify(templateEngine).process(eq(CONFIRMATION_EMAIL_TEMPLATE), contextCaptor.capture());
        assertThat(contextCaptor.getValue().getVariable(NAME1_VARIABLE)).isEqualTo(FIRST_NAME);
        assertThat(contextCaptor.getValue().getVariable(NAME2_VARIABLE)).isEqualTo(LAST_NAME);
    }

    private Registration registrationWithCongress() {
        Registration registration = new Registration();
        Congress congress = new Congress();
        congress.setContactPerson(FULL_NAME_EN_ORDER);
        congress.setContactEmail("congress@example.com");
        registration.setCongress(congress);
        return registration;
    }

    @Test
    void sendAllConfirmationPdfToEmail_sendsOneAttachmentPerPdf() {
        List<SendAllConfirmationPdfToEmailDTO> pdfList = List.of(
            new SendAllConfirmationPdfToEmailDTO(1, new byte[] {1, 2, 3}),
            new SendAllConfirmationPdfToEmailDTO(2, new byte[] {4, 5, 6}));

        mailService.sendAllConfirmationPdfToEmail(null, TO_ADDRESS, Locale.ENGLISH, pdfList);

        verify(javaMailSender).send(any(MimeMessage.class));
    }
}
