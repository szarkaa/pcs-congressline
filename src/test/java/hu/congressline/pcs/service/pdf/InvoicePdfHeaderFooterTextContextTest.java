package hu.congressline.pcs.service.pdf;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.context.MessageSource;

import java.util.List;
import java.util.Locale;

import hu.congressline.pcs.domain.Company;
import hu.congressline.pcs.domain.Congress;
import hu.congressline.pcs.domain.Invoice;
import hu.congressline.pcs.domain.InvoiceRegistration;
import hu.congressline.pcs.domain.Registration;
import hu.congressline.pcs.domain.enumeration.InvoiceType;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class InvoicePdfHeaderFooterTextContextTest {

    private static final String STORNO_TITLE = "STORNO INVOICE";
    private static final String PRO_FORMA_TITLE = "PRO FORMA INVOICE";
    private static final String PREPAYMENT_TITLE = "PREPAYMENT INVOICE";
    private static final String REGULAR_TITLE = "INVOICE";
    private static final String NAME_1 = "Acme Ltd.";
    private static final String BANK_NAME = "OTP";
    private static final String CONTACT_PERSON = "Jane Doe";

    @Mock
    private MessageSource messageSource;

    private Locale locale;

    @BeforeEach
    void setUp() {
        locale = Locale.ENGLISH;
        when(messageSource.getMessage(eq("invoice.pdf.invoiceStornoCaps"), any(), eq(locale))).thenReturn(STORNO_TITLE);
        when(messageSource.getMessage(eq("invoice.pdf.proFormaInvoiceCaps"), any(), eq(locale))).thenReturn(PRO_FORMA_TITLE);
        when(messageSource.getMessage(eq("invoice.pdf.prePaymentInvoiceCaps"), any(), eq(locale))).thenReturn(PREPAYMENT_TITLE);
        when(messageSource.getMessage(eq("invoice.pdf.invoiceCaps"), any(), eq(locale))).thenReturn(REGULAR_TITLE);
    }

    private InvoicePdfContext contextWith(InvoiceType invoiceType, boolean storno) {
        Invoice invoice = new Invoice();
        invoice.setPrintLocale("en");
        invoice.setInvoiceType(invoiceType);
        invoice.setStorno(storno);

        Registration registration = new Registration();
        registration.setCongress(new Congress());
        InvoiceRegistration invoiceRegistration = new InvoiceRegistration();
        invoiceRegistration.setInvoice(invoice);
        invoiceRegistration.setRegistration(registration);

        InvoicePdfContext context = new InvoicePdfContext(invoiceRegistration, List.of(), List.of());
        context.setCompany(new Company());
        return context;
    }

    @Test
    void constructor_whenStorno_usesStornoTitleRegardlessOfInvoiceType() {
        InvoicePdfHeaderFooterTextContext textContext = new InvoicePdfHeaderFooterTextContext(messageSource, contextWith(InvoiceType.PRO_FORMA, true));

        assertThat(textContext.getMainTitleLabel()).isEqualTo(STORNO_TITLE);
    }

    @Test
    void constructor_whenProFormaAndNotStorno_usesProFormaTitle() {
        InvoicePdfHeaderFooterTextContext textContext = new InvoicePdfHeaderFooterTextContext(messageSource, contextWith(InvoiceType.PRO_FORMA, false));

        assertThat(textContext.getMainTitleLabel()).isEqualTo(PRO_FORMA_TITLE);
    }

    @Test
    void constructor_whenPrepaymentAndNotStorno_usesPrepaymentTitle() {
        InvoicePdfHeaderFooterTextContext textContext = new InvoicePdfHeaderFooterTextContext(messageSource, contextWith(InvoiceType.PREPAYMENT, false));

        assertThat(textContext.getMainTitleLabel()).isEqualTo(PREPAYMENT_TITLE);
    }

    @Test
    void constructor_whenRegularAndNotStorno_usesRegularTitle() {
        InvoicePdfHeaderFooterTextContext textContext = new InvoicePdfHeaderFooterTextContext(messageSource, contextWith(InvoiceType.REGULAR, false));

        assertThat(textContext.getMainTitleLabel()).isEqualTo(REGULAR_TITLE);
    }

    @Test
    void constructor_whenOptionalFieldsAreNull_fallsBackToEmptyStrings() {
        InvoicePdfContext context = contextWith(InvoiceType.REGULAR, false);

        InvoicePdfHeaderFooterTextContext textContext = new InvoicePdfHeaderFooterTextContext(messageSource, context);

        assertThat(textContext.getCustomerName1Value()).isEmpty();
        assertThat(textContext.getCustomerName2Value()).isEmpty();
        assertThat(textContext.getBankNameValue()).isEmpty();
        assertThat(textContext.getSupplierManagerValue()).isEmpty();
    }

    @Test
    void constructor_mapsSupplierAndBankValuesFromContext() {
        InvoicePdfContext context = contextWith(InvoiceType.REGULAR, false);
        context.setName1(NAME_1);
        context.setBankName(BANK_NAME);
        context.setContactPerson(CONTACT_PERSON);

        InvoicePdfHeaderFooterTextContext textContext = new InvoicePdfHeaderFooterTextContext(messageSource, context);

        assertThat(textContext.getCustomerName1Value()).isEqualTo(NAME_1);
        assertThat(textContext.getBankNameValue()).isEqualTo(BANK_NAME);
        assertThat(textContext.getSupplierManagerValue()).isEqualTo(CONTACT_PERSON);
    }
}
