package hu.congressline.pcs.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import hu.congressline.pcs.config.ApplicationProperties;
import hu.congressline.pcs.domain.Company;
import hu.congressline.pcs.domain.Invoice;
import hu.congressline.pcs.domain.InvoiceItem;
import hu.congressline.pcs.domain.InvoiceNavValidation;
import hu.congressline.pcs.domain.enumeration.ChargeableItemType;
import hu.congressline.pcs.domain.enumeration.InvoiceNavStatus;
import hu.congressline.pcs.domain.enumeration.NavVatCategory;
import hu.congressline.pcs.domain.enumeration.VatRateType;
import hu.congressline.pcs.repository.InvoiceItemRepository;
import hu.congressline.pcs.repository.InvoiceNavValidationRepository;
import hu.gov.nav.schemas.ntca._1_0.common.BusinessResultCodeType;
import hu.gov.nav.schemas.ntca._1_0.common.TechnicalResultCodeType;
import hu.gov.nav.schemas.ntca._1_0.common.TechnicalValidationResultType;
import hu.gov.nav.schemas.osa._3_0.api.BusinessValidationResultType;
import hu.gov.nav.schemas.osa._3_0.api.InvoiceStatusType;
import hu.gov.nav.schemas.osa._3_0.api.ProcessingResultListType;
import hu.gov.nav.schemas.osa._3_0.api.ProcessingResultType;
import hu.gov.nav.schemas.osa._3_0.api.QueryTransactionStatusResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class NavOnlineServiceTest {

    private static final String COMPANY_NAME = "Congressline Kft.";
    private static final String HU = "HU";
    private static final String INVOICE_NUMBER = "INV-1";
    private static final String ATTENDEE_NAME = "Attendee Name";
    private static final String HUF = "HUF";
    private static final String ORIGINAL_INVOICE_NUMBER = "INV-0";
    private static final String EXEMPTION_REASON = "International exemption";

    @Mock
    private ApplicationProperties properties;
    @Mock
    private CompanyService companyService;
    @Mock
    private InvoiceItemRepository invoiceItemRepository;
    @Mock
    private InvoiceService invoiceService;
    @Mock
    private InvoiceNavValidationRepository invoiceNavValidationRepository;

    @InjectMocks
    private NavOnlineService navOnlineService;

    private Invoice invoice;
    private Company company;

    @BeforeEach
    void setUp() {
        // @PostConstruct is not invoked by plain Mockito @InjectMocks, but the JAXB factories
        // it sets up are required by every XML-building method under test.
        navOnlineService.init();

        company = new Company();
        company.setName(COMPANY_NAME);
        company.setCountryCode(HU);
        company.setZipCode("1111");
        company.setCity("Budapest");
        company.setStreetName("Fo");
        company.setPublicPlaceCategory("utca");
        company.setNumber("1");
        company.setTaxNumber("12345678-1-11");
        when(companyService.getCompanyProfile()).thenReturn(company);

        invoice = new Invoice();
        invoice.setId(1L);
        invoice.setInvoiceNumber(INVOICE_NUMBER);
        invoice.setCreatedDate(LocalDate.of(2026, 1, 15));
        invoice.setDateOfFulfilment(LocalDate.of(2026, 1, 15));
        invoice.setPaymentDeadline(LocalDate.of(2026, 1, 20));
        invoice.setBankAccount("HU00-0000-0000");
        invoice.setName1(ATTENDEE_NAME);
        invoice.setCountryCode(HU);
        invoice.setZipCode("2222");
        invoice.setCity("Debrecen");
        invoice.setStreet("Fo utca 2.");
        invoice.setVatRegNumber("87654321-2-22");
        invoice.setBillingMethod("TRANSFER");
        invoice.setStorno(false);
        invoice.setExchangeRate(BigDecimal.ONE);
        invoice.setNavVatCategory(NavVatCategory.DOMESTIC_NORMAL_VAT_TAX_NUMBER);
    }

    private InvoiceItem regularItem(String currency) {
        InvoiceItem item = new InvoiceItem();
        item.setItemName("Registration fee");
        item.setInvoice(invoice);
        item.setItemType(ChargeableItemType.REGISTRATION);
        item.setCurrency(currency);
        item.setUnit(1);
        item.setVatBase(new BigDecimal("100.00"));
        item.setVat(27);
        item.setVatValue(new BigDecimal("27.00"));
        item.setVatRateType(VatRateType.REGULAR);
        item.setTotal(new BigDecimal("127.00"));
        return item;
    }

    @Test
    void createInvoiceDataXml_domesticRegularInvoice_containsCoreInvoiceAndCompanyData() {
        when(invoiceItemRepository.findAllByInvoice(invoice)).thenReturn(List.of(regularItem(HUF)));

        String xml = navOnlineService.createInvoiceDataXml(invoice);

        assertThat(xml).contains(INVOICE_NUMBER).contains(COMPANY_NAME).contains(ATTENDEE_NAME);
    }

    @Test
    void createInvoiceDataXml_privatePersonCategory_setsPrivatePersonVatStatus() {
        invoice.setNavVatCategory(NavVatCategory.PRIVATE_PERSON);
        when(invoiceItemRepository.findAllByInvoice(invoice)).thenReturn(List.of(regularItem(HUF)));

        String xml = navOnlineService.createInvoiceDataXml(invoice);

        assertThat(xml).contains("PRIVATE_PERSON");
    }

    @Test
    void createInvoiceDataXml_stornoInvoice_referencesTheOriginalInvoiceNumber() {
        invoice.setStorno(true);
        invoice.setStornoInvoiceNumber(ORIGINAL_INVOICE_NUMBER);
        when(invoiceItemRepository.findAllByInvoice(invoice)).thenReturn(List.of(regularItem(HUF)));

        String xml = navOnlineService.createInvoiceDataXml(invoice);

        assertThat(xml).contains(ORIGINAL_INVOICE_NUMBER);
    }

    @Test
    void createInvoiceDataXml_nonHufCurrency_convertsAmountsUsingTheExchangeRate() {
        invoice.setExchangeRate(new BigDecimal("400.00"));
        when(invoiceItemRepository.findAllByInvoice(invoice)).thenReturn(List.of(regularItem("EUR")));

        String xml = navOnlineService.createInvoiceDataXml(invoice);

        // vatBase 100.00 EUR * 400.00 exchange rate = 40000.00 HUF
        assertThat(xml).contains("40000.00");
    }

    @Test
    void createInvoiceDataXml_vatExemptItem_setsVatExemptionReason() {
        InvoiceItem item = regularItem(HUF);
        item.setVatRateType(VatRateType.NAM);
        item.setVatExceptionReason(EXEMPTION_REASON);
        when(invoiceItemRepository.findAllByInvoice(invoice)).thenReturn(List.of(item));

        String xml = navOnlineService.createInvoiceDataXml(invoice);

        assertThat(xml).contains(EXEMPTION_REASON);
    }

    @Test
    void createInvoiceDataXml_unsupportedVatRateType_throwsIllegalStateException() {
        InvoiceItem item = regularItem(HUF);
        item.setVatRateType(VatRateType.TAM);
        when(invoiceItemRepository.findAllByInvoice(invoice)).thenReturn(List.of(item));

        assertThrows(IllegalStateException.class, () -> navOnlineService.createInvoiceDataXml(invoice));
    }

    @Test
    void checkPendingInvoiceNavStatus_whenNoInvoicesPending_doesNothing() {
        when(invoiceService.findAllByNavStatus(any())).thenReturn(List.of());

        navOnlineService.checkPendingInvoiceNavStatus();

        verify(invoiceNavValidationRepository, never()).deleteByInvoice(any());
        verify(invoiceService, never()).save(any(Invoice.class));
    }

    @Test
    void checkPendingInvoiceNavStatus_persistsValidationMessagesAndUpdatesInvoiceStatus() {
        when(invoiceService.findAllByNavStatus(Arrays.asList(InvoiceNavStatus.SENT, InvoiceNavStatus.RECEIVED, InvoiceNavStatus.PROCESSING)))
            .thenReturn(List.of(invoice));

        final QueryTransactionStatusResponse response = new QueryTransactionStatusResponse();
        final ProcessingResultListType resultList = new ProcessingResultListType();
        ProcessingResultType result = new ProcessingResultType();
        result.setInvoiceStatus(InvoiceStatusType.DONE);

        TechnicalValidationResultType techMessage = new TechnicalValidationResultType();
        techMessage.setValidationResultCode(TechnicalResultCodeType.ERROR);
        techMessage.setValidationErrorCode("TECH1");
        techMessage.setMessage("Technical issue");
        result.getTechnicalValidationMessages().add(techMessage);

        BusinessValidationResultType businessMessage = new BusinessValidationResultType();
        businessMessage.setValidationResultCode(BusinessResultCodeType.WARN);
        businessMessage.setValidationErrorCode("BUS1");
        businessMessage.setMessage("Business warning");
        result.getBusinessValidationMessages().add(businessMessage);

        resultList.getProcessingResult().add(result);
        response.setProcessingResults(resultList);

        NavOnlineService spyService = spy(navOnlineService);
        doReturn(response).when(spyService).checkTransactionStatus(1L);

        spyService.checkPendingInvoiceNavStatus();

        verify(invoiceNavValidationRepository).deleteByInvoice(invoice);
        verify(invoiceNavValidationRepository, times(2)).save(any(InvoiceNavValidation.class));
        verify(invoiceService).save(invoice);
        assertThat(invoice.getNavStatus()).isEqualTo(InvoiceNavStatus.DONE);
    }
}
