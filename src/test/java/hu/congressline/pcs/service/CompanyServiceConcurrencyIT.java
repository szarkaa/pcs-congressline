package hu.congressline.pcs.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import hu.congressline.pcs.IntegrationTest;
import hu.congressline.pcs.domain.Company;
import hu.congressline.pcs.repository.CompanyRepository;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Real-database check that concurrent transactions never receive the same invoice number. Every worker keeps its transaction open
 * for a while after taking a number (like InvoiceService.save does while it builds and stores the invoice), which is exactly
 * the window in which a plain synchronized method would let a second transaction read the old counter.
 */
@IntegrationTest
// the shared test profile uses a single connection, which would serialize all transactions and hide any race
@TestPropertySource(properties = "spring.datasource.hikari.maximum-pool-size=16")
class CompanyServiceConcurrencyIT {

    private static final int WORKERS = 8;
    private static final int ROUNDS_PER_WORKER = 3;
    private static final long HOLD_TRANSACTION_MS = 40;

    @Autowired
    private CompanyService companyService;

    @Autowired
    private CompanyRepository companyRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @BeforeEach
    void setUp() {
        Company company = companyRepository.findAll().stream().findFirst().orElseGet(this::newCompany);
        company.setInvoiceNumberPrefix("IT");
        company.setAnnualYearPrefix(LocalDate.now().getYear());
        company.setInvoiceNumber(0);
        company.setProFormaInvoiceNumber(0);
        companyRepository.save(company);
    }

    private Company newCompany() {
        Company company = new Company();
        company.setName("IT Company");
        company.setCountryCode("HU");
        company.setZipCode("1051");
        company.setCity("Budapest");
        company.setStreetName("Nador");
        company.setPublicPlaceCategory("utca");
        company.setNumber("16");
        company.setTaxNumber("12345678-1-11");
        return company;
    }

    @Test
    void concurrentTransactionsGetUniqueGaplessInvoiceNumbers() throws Exception {
        final List<String> numbers = runConcurrently(false);

        assertThat(numbers).hasSize(WORKERS * ROUNDS_PER_WORKER).doesNotHaveDuplicates();
        assertThat(companyRepository.findAll().get(0).getInvoiceNumber()).isEqualTo(WORKERS * ROUNDS_PER_WORKER);
    }

    @Test
    void concurrentProformaAndRegularNumbersStayIndependentAndUnique() throws Exception {
        final List<String> regular = runConcurrently(false);
        final List<String> proforma = runConcurrently(true);

        assertThat(regular).doesNotHaveDuplicates();
        assertThat(proforma).doesNotHaveDuplicates();
        final Company company = companyRepository.findAll().get(0);
        assertThat(company.getInvoiceNumber()).isEqualTo(WORKERS * ROUNDS_PER_WORKER);
        assertThat(company.getProFormaInvoiceNumber()).isEqualTo(WORKERS * ROUNDS_PER_WORKER);
    }

    @Test
    void mixedConcurrentRegularAndProformaRequestsDoNotLoseUpdates() throws Exception {
        final TransactionTemplate tx = new TransactionTemplate(transactionManager);
        final ExecutorService pool = Executors.newFixedThreadPool(WORKERS);
        final CountDownLatch start = new CountDownLatch(1);
        final List<Future<String>> futures = new ArrayList<>();
        for (int i = 0; i < WORKERS * 2; i++) {
            final boolean proforma = i % 2 == 0;
            futures.add(pool.submit(() -> {
                start.await();
                return tx.execute(status -> {
                    final String number = proforma ? companyService.getNextProformaInvoiceNumber() : companyService.getNextFullInvoiceNumber();
                    sleep();
                    return number;
                });
            }));
        }
        start.countDown();
        final List<String> all = new ArrayList<>();
        for (Future<String> f : futures) {
            all.add(f.get(60, TimeUnit.SECONDS));
        }
        pool.shutdown();

        assertThat(all).doesNotHaveDuplicates();
        final Company company = companyRepository.findAll().get(0);
        assertThat(company.getInvoiceNumber()).isEqualTo(WORKERS);
        assertThat(company.getProFormaInvoiceNumber()).isEqualTo(WORKERS);
    }

    private List<String> runConcurrently(boolean proforma) throws Exception {
        final TransactionTemplate tx = new TransactionTemplate(transactionManager);
        final ExecutorService pool = Executors.newFixedThreadPool(WORKERS);
        final CountDownLatch start = new CountDownLatch(1);
        final List<Future<List<String>>> futures = new ArrayList<>();
        for (int w = 0; w < WORKERS; w++) {
            futures.add(pool.submit(() -> {
                start.await();
                final List<String> mine = new ArrayList<>();
                for (int r = 0; r < ROUNDS_PER_WORKER; r++) {
                    mine.add(tx.execute(status -> {
                        final String number = proforma ? companyService.getNextProformaInvoiceNumber() : companyService.getNextFullInvoiceNumber();
                        sleep();
                        return number;
                    }));
                }
                return mine;
            }));
        }
        start.countDown();
        final List<String> all = new ArrayList<>();
        for (Future<List<String>> f : futures) {
            all.addAll(f.get(120, TimeUnit.SECONDS));
        }
        pool.shutdown();
        return all;
    }

    private static void sleep() {
        try {
            Thread.sleep(HOLD_TRANSACTION_MS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
