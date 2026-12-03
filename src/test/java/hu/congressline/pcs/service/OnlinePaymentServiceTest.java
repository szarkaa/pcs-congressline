package hu.congressline.pcs.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.util.List;

import hu.congressline.pcs.config.ApplicationProperties;
import hu.congressline.pcs.domain.Company;
import hu.congressline.pcs.domain.Congress;
import hu.congressline.pcs.domain.OnlineRegConfig;
import hu.congressline.pcs.domain.OnlineRegistration;
import hu.congressline.pcs.domain.PaymentTransaction;
import hu.congressline.pcs.domain.enumeration.PaymentSupplier;
import hu.congressline.pcs.repository.PaymentTransactionRepository;
import hu.congressline.pcs.service.dto.kh.PaymentInitResult;
import hu.congressline.pcs.service.dto.kh.PaymentStatusResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class OnlinePaymentServiceTest {

    private static final String INVALID_CURRENCY = "USD";
    private static final String PAY_ID = "PAY-1";
    private static final String HUF = "HUF";
    private static final String OK = "OK";

    @Mock
    private ApplicationProperties properties;
    @Mock
    private PaymentTransactionRepository paymentTransactionRepository;
    @Mock
    private CompanyService companyService;
    @Mock
    private CongressService congressService;
    @Mock
    private OnlineRegService onlineRegService;
    @Mock
    private PaymentCryptoService paymentCryptoService;

    @InjectMocks
    private OnlinePaymentService onlinePaymentService;

    @Test
    void getNextPaymentTrxId_incrementsAndPersistsTheCompanyCounter() {
        Company company = new Company();
        company.setPaymentTrxId(5);
        when(companyService.getCompanyProfile()).thenReturn(company);
        when(companyService.save(company)).thenAnswer(invocation -> invocation.getArgument(0));

        Integer result = onlinePaymentService.getNextPaymentTrxId();

        assertThat(result).isEqualTo(6);
        assertThat(company.getPaymentTrxId()).isEqualTo(6);
        verify(companyService).save(company);
    }

    @Test
    void preProcessStripePayment_setsTrxIdFromCompanyCounterAndSaves() {
        Company company = new Company();
        company.setPaymentTrxId(0);
        when(companyService.getCompanyProfile()).thenReturn(company);
        when(companyService.save(any(Company.class))).thenAnswer(invocation -> invocation.getArgument(0));
        OnlineRegistration onlineReg = new OnlineRegistration();
        when(onlineRegService.save(onlineReg)).thenAnswer(invocation -> invocation.getArgument(0));

        OnlineRegistration result = onlinePaymentService.preProcessStripePayment(onlineReg);

        assertThat(result.getPaymentTrxId()).isEqualTo("1");
        verify(onlineRegService).save(onlineReg);
    }

    @Test
    void sendPaymentReverseRequest_withInvalidCurrency_throwsBeforeAnyHttpCall() throws Exception {
        assertThrows(IllegalArgumentException.class, () -> onlinePaymentService.sendPaymentReverseRequest(PAY_ID, INVALID_CURRENCY));

        verify(paymentCryptoService, never()).createSignature(any(), any());
    }

    @Test
    void sendPaymentRefundRequest_withInvalidCurrency_throwsBeforeAnyHttpCall() throws Exception {
        assertThrows(IllegalArgumentException.class,
            () -> onlinePaymentService.sendPaymentRefundRequest(PAY_ID, BigDecimal.TEN, INVALID_CURRENCY));

        verify(paymentCryptoService, never()).createSignature(any(), any());
    }

    @Test
    void sendPaymentStatusRequest_withInvalidCurrency_throwsBeforeAnyHttpCall() throws Exception {
        assertThrows(IllegalArgumentException.class, () -> onlinePaymentService.sendPaymentStatusRequest(PAY_ID, INVALID_CURRENCY));

        verify(paymentCryptoService, never()).createSignature(any(), any());
    }

    @Test
    void makeStripePaymentCheckout_whenOnlineRegConfigNotFound_returnsNullWithoutCallingStripe() {
        Congress congress = new Congress();
        congress.setId(1L);
        OnlineRegistration onlineReg = new OnlineRegistration();
        onlineReg.setCongress(congress);
        when(congressService.getConfigByCongressId(1L)).thenReturn(null);

        assertThat(onlinePaymentService.makeStripePaymentCheckout(onlineReg)).isNull();
    }

    @Test
    void preProcessKHPayment_setsOrderNumberAndTrxIdFromInitResult() {
        Company company = new Company();
        company.setPaymentTrxId(0);
        when(companyService.getCompanyProfile()).thenReturn(company);
        when(companyService.save(any(Company.class))).thenAnswer(invocation -> invocation.getArgument(0));

        OnlineRegistration onlineReg = new OnlineRegistration();
        onlineReg.setCurrency(HUF);
        when(onlineRegService.getTotalAmountOfOnlineReg(onlineReg)).thenReturn(BigDecimal.TEN);
        PaymentInitResult initResult = mock(PaymentInitResult.class);
        when(initResult.getPayId()).thenReturn(PAY_ID);
        OnlinePaymentService spyService = spy(onlinePaymentService);
        doReturn(initResult).when(spyService).sendKHPaymentInitRequest(any(), any(), any());
        when(onlineRegService.save(onlineReg)).thenAnswer(invocation -> invocation.getArgument(0));

        String payId = spyService.preProcessKHPayment(onlineReg);

        assertThat(payId).isEqualTo(PAY_ID);
        assertThat(onlineReg.getPaymentTrxId()).isEqualTo(PAY_ID);
        assertThat(onlineReg.getPaymentTrxStatus()).isEqualTo("PAYMENT_INITIATED");
        assertThat(onlineReg.getPaymentOrderNumber()).isNotNull();
    }

    @Test
    void checkPendingPaymentResults_updatesOnlineRegOnlyWhenSupplierIsKH() {
        when(paymentTransactionRepository.findByPaymentTrxStatus(any())).thenReturn(List.of());

        Congress khCongress = new Congress();
        khCongress.setId(1L);
        OnlineRegistration khOnlineReg = new OnlineRegistration();
        // OnlineRegistration.equals() compares by id only and treats two null ids as equal,
        // so distinct ids are required here for Mockito's verify() calls to tell them apart.
        khOnlineReg.setId(10L);
        khOnlineReg.setCongress(khCongress);
        khOnlineReg.setCurrency(HUF);
        khOnlineReg.setPaymentTrxId(PAY_ID);

        Congress stripeCongress = new Congress();
        stripeCongress.setId(2L);
        OnlineRegistration stripeOnlineReg = new OnlineRegistration();
        stripeOnlineReg.setId(20L);
        stripeOnlineReg.setCongress(stripeCongress);
        stripeOnlineReg.setCurrency(HUF);

        when(onlineRegService.findAllByPaymentTrxStatus()).thenReturn(List.of(khOnlineReg, stripeOnlineReg));

        OnlineRegConfig khConfig = new OnlineRegConfig();
        khConfig.setPaymentSupplier(PaymentSupplier.KH);
        OnlineRegConfig stripeConfig = new OnlineRegConfig();
        stripeConfig.setPaymentSupplier(PaymentSupplier.STRIPE);
        when(congressService.getConfigByCongressId(1L)).thenReturn(khConfig);
        when(congressService.getConfigByCongressId(2L)).thenReturn(stripeConfig);

        PaymentStatusResult statusResult = new PaymentStatusResult(PAY_ID, 0, OK, 8);
        OnlinePaymentService spyService = spy(onlinePaymentService);
        doReturn(statusResult).when(spyService).sendPaymentStatusRequest(PAY_ID, HUF);
        when(onlineRegService.save(any(OnlineRegistration.class))).thenAnswer(invocation -> invocation.getArgument(0));

        spyService.checkPendingPaymentResults();

        verify(spyService).sendPaymentStatusRequest(PAY_ID, HUF);
        verify(onlineRegService).save(khOnlineReg);
        verify(onlineRegService, never()).save(stripeOnlineReg);
        assertThat(khOnlineReg.getPaymentTrxStatus()).isEqualTo("PAYMENT_SETTLED");
    }

    @Test
    void checkPendingPaymentResults_savesPaymentTransactionOnlyWhenStatusReachesAFinalState() {
        when(onlineRegService.findAllByPaymentTrxStatus()).thenReturn(List.of());

        Congress congress = new Congress();
        congress.setId(3L);
        PaymentTransaction transaction = new PaymentTransaction();
        transaction.setCongress(congress);
        transaction.setCurrency(HUF);
        transaction.setTransactionId(PAY_ID);
        when(paymentTransactionRepository.findByPaymentTrxStatus(any())).thenReturn(List.of(transaction));

        OnlineRegConfig khConfig = new OnlineRegConfig();
        khConfig.setPaymentSupplier(PaymentSupplier.KH);
        when(congressService.getConfigByCongressId(3L)).thenReturn(khConfig);

        PaymentStatusResult notYetFinal = new PaymentStatusResult(PAY_ID, 0, OK, 2);
        OnlinePaymentService spyService = spy(onlinePaymentService);
        doReturn(notYetFinal).when(spyService).sendPaymentStatusRequest(PAY_ID, HUF);

        spyService.checkPendingPaymentResults();

        verify(paymentTransactionRepository, never()).save(any(PaymentTransaction.class));
    }
}
