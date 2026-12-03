package hu.congressline.pcs.service.pdf;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import hu.congressline.pcs.domain.Congress;
import hu.congressline.pcs.domain.Registration;
import hu.congressline.pcs.domain.enumeration.ChargeableItemType;
import hu.congressline.pcs.web.rest.vm.ConfirmationTitleType;

import static org.assertj.core.api.Assertions.assertThat;

class ConfirmationPdfContextTest {

    private static final String CONTACT_EMAIL = "jane@example.com";
    private static final String OPTIONAL_TEXT = "optional text";

    @Test
    void noArgConstructor_initializesEmptyCollections() {
        ConfirmationPdfContext context = new ConfirmationPdfContext();

        assertThat(context.getIgnoredChargeableItemIdList()).isEmpty();
        assertThat(context.getChargedServiceAmountsMap()).isEmpty();
        assertThat(context.getActivePayingGroups()).isEmpty();
    }

    @Test
    void fullConstructor_mapsFieldsAndContactEmailFromRegistrationCongress() {
        Congress congress = new Congress();
        congress.setContactEmail(CONTACT_EMAIL);
        Registration registration = new Registration();
        registration.setCongress(congress);

        Map<ChargeableItemType, BigDecimal> amounts = Map.of(ChargeableItemType.HOTEL, BigDecimal.TEN);
        List<Long> ignoredIds = List.of(1L, 2L);

        ConfirmationPdfContext context = new ConfirmationPdfContext(OPTIONAL_TEXT, ConfirmationTitleType.PRO_FORMA_INVOICE, "en", registration,
            ignoredIds, amounts);

        assertThat(context.getConfirmationTitleType()).isEqualTo(ConfirmationTitleType.PRO_FORMA_INVOICE);
        assertThat(context.getRegistration()).isEqualTo(registration);
        assertThat(context.getIgnoredChargeableItemIdList()).isEqualTo(ignoredIds);
        assertThat(context.getChargedServiceAmountsMap()).isEqualTo(amounts);
        assertThat(context.getContactEmail()).isEqualTo(CONTACT_EMAIL);
        assertThat(context.getOptionalText()).isEqualTo(OPTIONAL_TEXT);
    }
}
