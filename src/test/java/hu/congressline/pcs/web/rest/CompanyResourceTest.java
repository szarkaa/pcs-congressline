package hu.congressline.pcs.web.rest;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.net.URISyntaxException;

import hu.congressline.pcs.domain.Company;
import hu.congressline.pcs.service.CompanyService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CompanyResourceTest {

    @Mock
    private CompanyService companyService;

    @InjectMocks
    private CompanyResource resource;

    /** The client must never be able to move the counters or the year marker, otherwise the yearly reset is silently skipped. */
    @Test
    void updateKeepsCountersAndYearPrefixFromStoredCompany() throws URISyntaxException {
        final Company stored = new Company();
        stored.setInvoiceNumber(120);
        stored.setProFormaInvoiceNumber(15);
        stored.setAnnualYearPrefix(2026);
        when(companyService.getCompanyProfile()).thenReturn(stored);
        when(companyService.save(any(Company.class))).thenAnswer(inv -> inv.getArgument(0));

        final Company incoming = new Company();
        incoming.setInvoiceNumber(1);
        incoming.setProFormaInvoiceNumber(1);
        incoming.setAnnualYearPrefix(2099);

        resource.update(incoming);

        final ArgumentCaptor<Company> captor = ArgumentCaptor.forClass(Company.class);
        verify(companyService).save(captor.capture());
        assertThat(captor.getValue().getInvoiceNumber()).isEqualTo(120);
        assertThat(captor.getValue().getProFormaInvoiceNumber()).isEqualTo(15);
        assertThat(captor.getValue().getAnnualYearPrefix()).isEqualTo(2026);
    }
}
