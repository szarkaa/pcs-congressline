package hu.congressline.pcs.service.pdf;

import org.junit.jupiter.api.Test;

import java.util.List;

import hu.congressline.pcs.domain.Congress;
import hu.congressline.pcs.domain.Invoice;
import hu.congressline.pcs.domain.InvoiceCongress;
import hu.congressline.pcs.domain.InvoiceItem;

import static org.assertj.core.api.Assertions.assertThat;

class MiscInvoicePdfContextTest {

    private static final String CURRENCY_EUR = "EUR";
    private static final String NAME_3 = "Finance Dept.";
    private static final String CONTACT_EMAIL = "jane@example.com";

    private InvoiceCongress invoiceCongressWith(Invoice invoice) {
        Congress congress = new Congress();
        congress.setContactEmail(CONTACT_EMAIL);

        InvoiceCongress invoiceCongress = new InvoiceCongress();
        invoiceCongress.setInvoice(invoice);
        invoiceCongress.setCongress(congress);
        return invoiceCongress;
    }

    private Invoice baseInvoice() {
        Invoice invoice = new Invoice();
        invoice.setOptionalText("optional text");
        invoice.setPrintLocale("en");
        invoice.setName3(NAME_3);
        return invoice;
    }

    @Test
    void constructor_mapsInvoiceAndCongressFields() {
        InvoiceCongress invoiceCongress = invoiceCongressWith(baseInvoice());

        MiscInvoicePdfContext context = new MiscInvoicePdfContext(invoiceCongress, List.of());

        assertThat(context.getName3()).isEqualTo(NAME_3);
        assertThat(context.getContactEmail()).isEqualTo(CONTACT_EMAIL);
        assertThat(context.getCongress()).isEqualTo(invoiceCongress.getCongress());
    }

    @Test
    void constructor_whenInvoiceItemsPresent_usesTheirCurrency() {
        InvoiceItem invoiceItem = new InvoiceItem();
        invoiceItem.setCurrency(CURRENCY_EUR);

        MiscInvoicePdfContext context = new MiscInvoicePdfContext(invoiceCongressWith(baseInvoice()), List.of(invoiceItem));

        assertThat(context.getCurrency()).isEqualTo(CURRENCY_EUR);
    }

    @Test
    void constructor_whenInvoiceItemsEmpty_leavesCurrencyNull() {
        MiscInvoicePdfContext context = new MiscInvoicePdfContext(invoiceCongressWith(baseInvoice()), List.of());

        assertThat(context.getCurrency()).isNull();
    }
}
