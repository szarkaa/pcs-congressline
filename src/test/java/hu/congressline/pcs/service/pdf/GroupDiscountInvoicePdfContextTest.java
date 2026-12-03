package hu.congressline.pcs.service.pdf;

import org.junit.jupiter.api.Test;

import java.util.List;

import hu.congressline.pcs.domain.Congress;
import hu.congressline.pcs.domain.Invoice;
import hu.congressline.pcs.domain.InvoiceItem;
import hu.congressline.pcs.domain.InvoicePayingGroup;
import hu.congressline.pcs.domain.PayingGroup;

import static org.assertj.core.api.Assertions.assertThat;

class GroupDiscountInvoicePdfContextTest {

    private static final String CURRENCY_EUR = "EUR";
    private static final String BANK_NAME = "OTP";
    private static final String CONTACT_PERSON = "Jane Doe";

    private InvoicePayingGroup invoicePayingGroupWith(Invoice invoice) {
        Congress congress = new Congress();
        congress.setContactPerson(CONTACT_PERSON);
        PayingGroup payingGroup = new PayingGroup();
        payingGroup.setCongress(congress);

        InvoicePayingGroup invoicePayingGroup = new InvoicePayingGroup();
        invoicePayingGroup.setInvoice(invoice);
        invoicePayingGroup.setPayingGroup(payingGroup);
        return invoicePayingGroup;
    }

    private Invoice baseInvoice() {
        Invoice invoice = new Invoice();
        invoice.setOptionalText("optional text");
        invoice.setPrintLocale("en");
        invoice.setBankName(BANK_NAME);
        return invoice;
    }

    @Test
    void constructor_mapsInvoiceAndPayingGroupFields() {
        InvoicePayingGroup invoicePayingGroup = invoicePayingGroupWith(baseInvoice());

        GroupDiscountInvoicePdfContext context = new GroupDiscountInvoicePdfContext(invoicePayingGroup, List.of());

        assertThat(context.getBankName()).isEqualTo(BANK_NAME);
        assertThat(context.getContactPerson()).isEqualTo(CONTACT_PERSON);
        assertThat(context.getPayingGroup()).isEqualTo(invoicePayingGroup.getPayingGroup());
    }

    @Test
    void constructor_whenInvoiceItemsPresent_usesTheirCurrency() {
        InvoiceItem invoiceItem = new InvoiceItem();
        invoiceItem.setCurrency(CURRENCY_EUR);

        GroupDiscountInvoicePdfContext context = new GroupDiscountInvoicePdfContext(invoicePayingGroupWith(baseInvoice()), List.of(invoiceItem));

        assertThat(context.getCurrency()).isEqualTo(CURRENCY_EUR);
    }

    @Test
    void constructor_whenInvoiceItemsEmpty_leavesCurrencyNull() {
        GroupDiscountInvoicePdfContext context = new GroupDiscountInvoicePdfContext(invoicePayingGroupWith(baseInvoice()), List.of());

        assertThat(context.getCurrency()).isNull();
    }
}
