package hu.congressline.pcs.service.pdf;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import hu.congressline.pcs.domain.Congress;
import hu.congressline.pcs.domain.Invoice;
import hu.congressline.pcs.domain.InvoiceCharge;
import hu.congressline.pcs.domain.InvoiceItem;
import hu.congressline.pcs.domain.InvoiceRegistration;
import hu.congressline.pcs.domain.Registration;
import hu.congressline.pcs.domain.enumeration.ChargeableItemType;
import hu.congressline.pcs.domain.enumeration.InvoiceType;

import static org.assertj.core.api.Assertions.assertThat;

class InvoicePdfContextTest {

    private static final String CURRENCY_HUF = "HUF";
    private static final String CURRENCY_EUR = "EUR";
    private static final String CONTACT_PERSON = "Jane Doe";
    private static final String CONTACT_EMAIL = "jane@example.com";
    private static final String NAME_1 = "Acme Ltd.";
    private static final String BANK_NAME = "OTP";
    private static final String INVOICE_NUMBER = "INV-1";
    private static final String HU_FORMATTED_DATE = "2026-01-05";

    private InvoiceRegistration invoiceRegistrationWith(Invoice invoice) {
        Registration registration = new Registration();
        Congress congress = new Congress();
        congress.setContactPerson(CONTACT_PERSON);
        congress.setContactEmail(CONTACT_EMAIL);
        registration.setCongress(congress);

        InvoiceRegistration invoiceRegistration = new InvoiceRegistration();
        invoiceRegistration.setInvoice(invoice);
        invoiceRegistration.setRegistration(registration);
        return invoiceRegistration;
    }

    private Invoice baseInvoice() {
        Invoice invoice = new Invoice();
        invoice.setOptionalText("optional text");
        invoice.setPrintLocale("en");
        invoice.setName1(NAME_1);
        invoice.setInvoiceType(InvoiceType.REGULAR);
        return invoice;
    }

    @Test
    void constructor_mapsInvoiceAndRegistrationFields() {
        Invoice invoice = baseInvoice();
        invoice.setBankName(BANK_NAME);
        invoice.setInvoiceNumber(INVOICE_NUMBER);
        InvoiceRegistration invoiceRegistration = invoiceRegistrationWith(invoice);

        InvoicePdfContext context = new InvoicePdfContext(invoiceRegistration, List.of(), List.of());

        assertThat(context.getBankName()).isEqualTo(BANK_NAME);
        assertThat(context.getInvoiceNumber()).isEqualTo(INVOICE_NUMBER);
        assertThat(context.getName1()).isEqualTo(NAME_1);
        assertThat(context.getRegistration()).isEqualTo(invoiceRegistration.getRegistration());
        assertThat(context.getContactPerson()).isEqualTo(CONTACT_PERSON);
        assertThat(context.getContactEmail()).isEqualTo(CONTACT_EMAIL);
    }

    @Test
    void constructor_whenStornoIsNull_resolvesToFalse() {
        Invoice invoice = baseInvoice();
        invoice.setStorno(null);

        InvoicePdfContext context = new InvoicePdfContext(invoiceRegistrationWith(invoice), List.of(), List.of());

        assertThat(context.getStorno()).isFalse();
    }

    @Test
    void constructor_whenStornoIsTrue_resolvesToTrue() {
        Invoice invoice = baseInvoice();
        invoice.setStorno(true);

        InvoicePdfContext context = new InvoicePdfContext(invoiceRegistrationWith(invoice), List.of(), List.of());

        assertThat(context.getStorno()).isTrue();
    }

    @Test
    void constructor_whenHungarianLocale_usesHungarianDateFormat() {
        Invoice invoice = baseInvoice();
        invoice.setPrintLocale("hu");

        InvoicePdfContext context = new InvoicePdfContext(invoiceRegistrationWith(invoice), List.of(), List.of());

        assertThat(context.getFormatter().format(LocalDate.of(2026, 1, 5))).isEqualTo(HU_FORMATTED_DATE);
    }

    @Test
    void constructor_whenNonHungarianLocale_doesNotUseHungarianDateFormat() {
        InvoicePdfContext context = new InvoicePdfContext(invoiceRegistrationWith(baseInvoice()), List.of(), List.of());

        assertThat(context.getFormatter().format(LocalDate.of(2026, 1, 5))).isNotEqualTo(HU_FORMATTED_DATE);
    }

    @Test
    void constructor_aggregatesInvoiceChargesByType_andDefaultsMissingTypesToZero() {
        InvoiceCharge hotelCharge1 = new InvoiceCharge();
        hotelCharge1.setItemType(ChargeableItemType.HOTEL);
        hotelCharge1.setAmount(new BigDecimal("10"));
        InvoiceCharge hotelCharge2 = new InvoiceCharge();
        hotelCharge2.setItemType(ChargeableItemType.HOTEL);
        hotelCharge2.setAmount(new BigDecimal("5"));
        InvoiceCharge optionalServiceCharge = new InvoiceCharge();
        optionalServiceCharge.setItemType(ChargeableItemType.OPTIONAL_SERVICE);
        optionalServiceCharge.setAmount(new BigDecimal("2"));

        InvoicePdfContext context = new InvoicePdfContext(invoiceRegistrationWith(baseInvoice()), List.of(),
            List.of(hotelCharge1, hotelCharge2, optionalServiceCharge));

        assertThat(context.getChargedServiceAmountsMap())
            .containsEntry(ChargeableItemType.HOTEL, new BigDecimal("15"))
            .containsEntry(ChargeableItemType.OPTIONAL_SERVICE, new BigDecimal("2"))
            .containsEntry(ChargeableItemType.REGISTRATION, BigDecimal.ZERO)
            .containsEntry(ChargeableItemType.MISCELLANEOUS, BigDecimal.ZERO);
    }

    @Test
    void constructor_whenInvoiceItemsPresent_usesTheirCurrency() {
        InvoiceItem invoiceItem = new InvoiceItem();
        invoiceItem.setCurrency(CURRENCY_EUR);
        InvoiceCharge invoiceCharge = new InvoiceCharge();
        invoiceCharge.setItemType(ChargeableItemType.HOTEL);
        invoiceCharge.setAmount(BigDecimal.ONE);
        invoiceCharge.setCurrency(CURRENCY_HUF);

        InvoicePdfContext context = new InvoicePdfContext(invoiceRegistrationWith(baseInvoice()), List.of(invoiceItem), List.of(invoiceCharge));

        assertThat(context.getCurrency()).isEqualTo(CURRENCY_EUR);
    }

    @Test
    void constructor_whenInvoiceItemsEmpty_fallsBackToChargeCurrency() {
        InvoiceCharge invoiceCharge = new InvoiceCharge();
        invoiceCharge.setItemType(ChargeableItemType.HOTEL);
        invoiceCharge.setAmount(BigDecimal.ONE);
        invoiceCharge.setCurrency(CURRENCY_HUF);

        InvoicePdfContext context = new InvoicePdfContext(invoiceRegistrationWith(baseInvoice()), List.of(), List.of(invoiceCharge));

        assertThat(context.getCurrency()).isEqualTo(CURRENCY_HUF);
    }

    @Test
    void constructor_whenBothItemsAndChargesEmpty_leavesCurrencyNull() {
        InvoicePdfContext context = new InvoicePdfContext(invoiceRegistrationWith(baseInvoice()), List.of(), List.of());

        assertThat(context.getCurrency()).isNull();
    }
}
