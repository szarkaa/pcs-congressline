package hu.congressline.pcs.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import hu.congressline.pcs.domain.Company;
import hu.congressline.pcs.repository.CompanyRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CompanyServiceTest {

    private static final ZoneId ZONE = ZoneId.of("Europe/Budapest");
    private static final String JAN_2 = "2027-01-02T09:00:00";
    private static final String JAN_3 = "2027-01-03T09:00:00";
    private static final String FIRST_2027 = "2027/PCS/00001";

    @Mock
    private CompanyRepository companyRepository;

    private CompanyService service;
    private Company company;

    @BeforeEach
    void setUp() {
        service = new CompanyService(companyRepository);
        company = new Company();
        company.setInvoiceNumberPrefix("PCS");
        when(companyRepository.findFirstByOrderByIdAsc()).thenReturn(Optional.of(company));
        when(companyRepository.count()).thenReturn(1L);
        when(companyRepository.findAll()).thenReturn(List.of(company));
        when(companyRepository.save(any(Company.class))).thenAnswer(inv -> inv.getArgument(0));
        setDate("2026-12-15T10:00:00");
    }

    private void setDate(String localDateTime) {
        service.setClock(Clock.fixed(LocalDateTime.parse(localDateTime).atZone(ZONE).toInstant(), ZONE));
    }

    private void state(int year, int invoice, int proForma) {
        company.setAnnualYearPrefix(year);
        company.setInvoiceNumber(invoice);
        company.setProFormaInvoiceNumber(proForma);
    }

    @Test
    void invoiceNumberIncrementsWithinTheSameYear() {
        state(2026, 41, 7);

        assertThat(service.generateInvoiceNumber()).isEqualTo(42);
        assertThat(service.generateInvoiceNumber()).isEqualTo(43);
        assertThat(company.getAnnualYearPrefix()).isEqualTo(2026);
        assertThat(company.getProFormaInvoiceNumber()).isEqualTo(7);
    }

    @Test
    void proformaNumberIncrementsWithinTheSameYear() {
        state(2026, 41, 7);

        assertThat(service.generateProformaInvoiceNumber()).isEqualTo(8);
        assertThat(service.generateProformaInvoiceNumber()).isEqualTo(9);
        assertThat(company.getInvoiceNumber()).isEqualTo(41);
    }

    @Test
    void firstInvoiceOfNewYearStartsFromOne() {
        state(2026, 500, 30);
        setDate(JAN_2);

        assertThat(service.generateInvoiceNumber()).isEqualTo(1);
        assertThat(company.getAnnualYearPrefix()).isEqualTo(2027);
    }

    @Test
    void firstProformaOfNewYearStartsFromOne() {
        state(2026, 500, 30);
        setDate(JAN_2);

        assertThat(service.generateProformaInvoiceNumber()).isEqualTo(1);
        assertThat(company.getAnnualYearPrefix()).isEqualTo(2027);
    }

    /** Regression: a pro forma issued first in the new year used to leave the invoice counter on last year's value. */
    @Test
    void invoiceCounterIsResetEvenWhenProformaWasFirstInNewYear() {
        state(2026, 500, 30);
        setDate(JAN_3);

        assertThat(service.generateProformaInvoiceNumber()).isEqualTo(1);
        assertThat(service.generateInvoiceNumber()).isEqualTo(1);
        assertThat(service.generateInvoiceNumber()).isEqualTo(2);
    }

    @Test
    void proformaCounterIsResetEvenWhenInvoiceWasFirstInNewYear() {
        state(2026, 500, 30);
        setDate(JAN_3);

        assertThat(service.generateInvoiceNumber()).isEqualTo(1);
        assertThat(service.generateProformaInvoiceNumber()).isEqualTo(1);
        assertThat(service.generateProformaInvoiceNumber()).isEqualTo(2);
    }

    @Test
    void resetHappensOnlyOncePerYear() {
        state(2026, 500, 30);
        setDate(JAN_3);

        service.generateInvoiceNumber();
        service.generateProformaInvoiceNumber();
        service.generateInvoiceNumber();

        assertThat(company.getInvoiceNumber()).isEqualTo(2);
        assertThat(company.getProFormaInvoiceNumber()).isEqualTo(1);
    }

    @Test
    void multipleYearsSkippedStillResets() {
        state(2024, 500, 30);
        setDate("2027-03-01T09:00:00");

        assertThat(service.generateInvoiceNumber()).isEqualTo(1);
        assertThat(company.getProFormaInvoiceNumber()).isZero();
        assertThat(company.getAnnualYearPrefix()).isEqualTo(2027);
    }

    @Test
    void yearBoundaryUsesConfiguredZone() {
        state(2026, 500, 30);
        setDate("2026-12-31T23:59:59");
        assertThat(service.generateInvoiceNumber()).isEqualTo(501);

        setDate("2027-01-01T00:00:00");
        assertThat(service.generateInvoiceNumber()).isEqualTo(1);
    }

    @Test
    void nullYearPrefixIsTreatedAsNewYear() {
        state(2026, 5, 5);
        company.setAnnualYearPrefix(null);

        assertThat(service.generateInvoiceNumber()).isEqualTo(1);
        assertThat(company.getAnnualYearPrefix()).isEqualTo(2026);
        assertThat(company.getProFormaInvoiceNumber()).isZero();
    }

    @Test
    void fullInvoiceNumberIsFormattedWithYearPrefixAndPadding() {
        state(2026, 41, 0);

        assertThat(service.getNextFullInvoiceNumber()).isEqualTo("2026/PCS/00042");
    }

    @Test
    void fullInvoiceNumberRestartsInNewYear() {
        state(2026, 41, 0);
        setDate("2027-01-04T09:00:00");

        assertThat(service.getNextFullInvoiceNumber()).isEqualTo(FIRST_2027);
    }

    @Test
    void proformaNumberIsFormattedWithYearAndPadding() {
        state(2026, 0, 11);

        assertThat(service.getNextProformaInvoiceNumber()).isEqualTo("EB/2026/00012");
    }

    @Test
    void realWorldSequenceAcrossYearEndKeepsBothSeriesConsistent() {
        state(2026, 812, 64);
        setDate("2027-01-05T08:00:00");

        assertThat(service.getNextProformaInvoiceNumber()).isEqualTo("EB/2027/00001");
        assertThat(service.getNextFullInvoiceNumber()).isEqualTo(FIRST_2027);
        assertThat(service.getNextFullInvoiceNumber()).isEqualTo("2027/PCS/00002");
        assertThat(service.getNextProformaInvoiceNumber()).isEqualTo("EB/2027/00002");
    }

    @Test
    void systemClockDefaultStartsCounterInCurrentYear() {
        service = new CompanyService(companyRepository);
        state(2000, 9, 9);

        assertThat(service.generateInvoiceNumber()).isEqualTo(1);
        assertThat(company.getAnnualYearPrefix()).isEqualTo(LocalDate.now().getYear());
    }

    /** Counter generation must go through the locking query, otherwise concurrent transactions can read the same value. */
    @Test
    void numberGenerationUsesTheLockingLookup() {
        state(2026, 1, 1);

        service.generateInvoiceNumber();
        service.generateProformaInvoiceNumber();

        verify(companyRepository, times(2)).findFirstByOrderByIdAsc();
        verify(companyRepository, never()).findAll();
    }

    @Test
    void missingCompanyProfileStartsCountingFromOne() {
        when(companyRepository.findFirstByOrderByIdAsc()).thenReturn(Optional.empty());
        when(companyRepository.count()).thenReturn(0L);

        assertThat(service.generateInvoiceNumber()).isEqualTo(1);
    }
}
