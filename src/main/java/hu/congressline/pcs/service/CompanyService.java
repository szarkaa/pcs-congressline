package hu.congressline.pcs.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.DecimalFormat;
import java.time.Clock;
import java.time.LocalDate;

import hu.congressline.pcs.domain.Company;
import hu.congressline.pcs.repository.CompanyRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
@Service
@Transactional
public class CompanyService {

    private static final String INVOICE_NUMBER_PATTERN = "00000";

    private final CompanyRepository companyRepository;

    /** Overridable in tests to simulate year changes. */
    private Clock clock = Clock.systemDefaultZone();

    void setClock(Clock clock) {
        this.clock = clock;
    }

    @SuppressWarnings("MissingJavadocMethod")
    public Company save(Company company) {
        log.debug("Request to save Company : {}", company);
        return companyRepository.save(company);
    }

    @SuppressWarnings("MissingJavadocMethod")
    @Transactional(readOnly = true)
    public Company getCompanyProfile() {
        Company company;
        if (companyRepository.count() > 0) {
            company = companyRepository.findAll().get(0);
        } else {
            company = new Company();
            company.setInvoiceNumber(0);
        }
        return company;
    }

    /**
     * Loads the company profile under a row lock held until the current transaction ends, so that counter updates are serialized.
     * A plain synchronized block is not enough: the lock would be released before the transaction commits.
     */
    private Company getCompanyProfileForUpdate() {
        return companyRepository.findFirstByOrderByIdAsc().orElseGet(this::getCompanyProfile);
    }

    @SuppressWarnings("MissingJavadocMethod")
    @Transactional
    public Integer generateInvoiceNumber() {
        Company companyProfile = getCompanyProfileForUpdate();
        rollOverYearIfNeeded(companyProfile);
        companyProfile.setInvoiceNumber(companyProfile.getInvoiceNumber() + 1);
        return save(companyProfile).getInvoiceNumber();
    }

    @SuppressWarnings("MissingJavadocMethod")
    @Transactional
    public Integer generateProformaInvoiceNumber() {
        Company companyProfile = getCompanyProfileForUpdate();
        rollOverYearIfNeeded(companyProfile);
        companyProfile.setProFormaInvoiceNumber(companyProfile.getProFormaInvoiceNumber() + 1);
        return save(companyProfile).getProFormaInvoiceNumber();
    }

    /**
     * Both counters share the single annualYearPrefix, so they must always be reset together when the year changes.
     * Resetting only the counter being requested leaves the other one stuck on last year's value.
     */
    private void rollOverYearIfNeeded(Company company) {
        final int currentYear = LocalDate.now(clock).getYear();
        if (!Integer.valueOf(currentYear).equals(company.getAnnualYearPrefix())) {
            log.info("Year changed from {} to {}, resetting invoice counters", company.getAnnualYearPrefix(), currentYear);
            company.setAnnualYearPrefix(currentYear);
            company.setInvoiceNumber(0);
            company.setProFormaInvoiceNumber(0);
        }
    }

    @SuppressWarnings("MissingJavadocMethod")
    @Transactional
    public String getNextFullInvoiceNumber() {
        final Integer invoiceNumber = generateInvoiceNumber();
        final Company companyProfile = getCompanyProfile();
        return companyProfile.getAnnualYearPrefix() + "/" + companyProfile.getInvoiceNumberPrefix() + "/" + new DecimalFormat(INVOICE_NUMBER_PATTERN).format(invoiceNumber);
    }

    @SuppressWarnings("MissingJavadocMethod")
    @Transactional
    public String getNextProformaInvoiceNumber() {
        final Integer invoiceNumber = generateProformaInvoiceNumber();
        final Company companyProfile = getCompanyProfile();
        return "EB/" + companyProfile.getAnnualYearPrefix() + "/" + new DecimalFormat(INVOICE_NUMBER_PATTERN).format(invoiceNumber);
    }
}
