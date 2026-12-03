package hu.congressline.pcs.service.pdf;

import org.junit.jupiter.api.Test;

import java.util.List;

import hu.congressline.pcs.domain.OnlineRegistration;
import hu.congressline.pcs.domain.OnlineRegistrationOptionalService;
import hu.congressline.pcs.domain.OnlineRegistrationRegistrationType;

import static org.assertj.core.api.Assertions.assertThat;

class OnlineRegPdfContextTest {

    @Test
    void constructor_mapsFieldsAndHardcodesEnglishLocale() {
        OnlineRegistration onlineReg = new OnlineRegistration();
        List<OnlineRegistrationRegistrationType> orrts = List.of(new OnlineRegistrationRegistrationType());
        List<OnlineRegistrationOptionalService> oros = List.of(new OnlineRegistrationOptionalService());

        OnlineRegPdfContext context = new OnlineRegPdfContext(onlineReg, orrts, oros);

        assertThat(context.getOnlineReg()).isEqualTo(onlineReg);
        assertThat(context.getOrrts()).isEqualTo(orrts);
        assertThat(context.getOros()).isEqualTo(oros);
        assertThat(context.getLocale().getLanguage()).isEqualTo("en");
    }
}
