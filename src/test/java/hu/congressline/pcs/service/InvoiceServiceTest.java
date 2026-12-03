package hu.congressline.pcs.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import hu.congressline.pcs.domain.ChargeableItemInvoiceHistory;
import hu.congressline.pcs.domain.ChargedService;
import hu.congressline.pcs.domain.ChargedServiceInvoiceHistory;
import hu.congressline.pcs.domain.Invoice;
import hu.congressline.pcs.domain.InvoiceRegistration;
import hu.congressline.pcs.domain.OrderedOptionalService;
import hu.congressline.pcs.domain.Registration;
import hu.congressline.pcs.domain.RegistrationRegistrationType;
import hu.congressline.pcs.domain.RoomReservationRegistration;
import hu.congressline.pcs.domain.enumeration.ChargeableItemType;
import hu.congressline.pcs.repository.ChargeableItemInvoiceHistoryRepository;
import hu.congressline.pcs.repository.ChargedServiceInvoiceHistoryRepository;
import hu.congressline.pcs.repository.CountryRepository;
import hu.congressline.pcs.repository.InvoiceChargeRepository;
import hu.congressline.pcs.repository.InvoiceItemRepository;
import hu.congressline.pcs.repository.InvoiceRegistrationRepository;
import hu.congressline.pcs.repository.InvoiceRepository;
import hu.congressline.pcs.repository.OrderedOptionalServiceRepository;
import hu.congressline.pcs.repository.RegistrationRegistrationTypeRepository;
import hu.congressline.pcs.repository.RoomReservationRegistrationRepository;
import hu.congressline.pcs.service.dto.InvoiceDTO;
import hu.congressline.pcs.web.rest.vm.SetPaymentDateVM;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class InvoiceServiceTest {

    private static final String INV_1 = "INV-1";
    private static final String INV_2 = "INV-2";
    private static final String TRANSFER = "TRANSFER";

    @Mock
    private RegistrationRegistrationTypeRepository rrtRepository;
    @Mock
    private RoomReservationRegistrationRepository rrrRepository;
    @Mock
    private OrderedOptionalServiceRepository oosRepository;
    @Mock
    private InvoiceRepository invoiceRepository;
    @Mock
    private InvoiceItemRepository invoiceItemRepository;
    @Mock
    private InvoiceRegistrationRepository invoiceRegistrationRepository;
    @Mock
    private ChargeableItemInvoiceHistoryRepository chargeableItemInvoiceHistoryRepository;
    @Mock
    private ChargedServiceInvoiceHistoryRepository chargedServiceInvoiceHistoryRepository;
    @Mock
    private CompanyService companyService;
    @Mock
    private ChargedServiceService chargedServiceService;
    @Mock
    private RegistrationService registrationService;
    @Mock
    private DiscountService discountService;
    @Mock
    private InvoiceChargeRepository invoiceChargeRepository;
    @Mock
    private PriceService priceService;
    @Mock
    private CurrencyService currencyService;
    @Mock
    private CountryRepository countyRepository;

    @InjectMocks
    private InvoiceService invoiceService;

    private Invoice invoice;

    @BeforeEach
    void setUp() {
        invoice = new Invoice();
        invoice.setId(1L);
        invoice.setInvoiceNumber(INV_1);
        invoice.setStornired(false);
    }

    @Test
    void getById_whenFound_returnsInvoice() {
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(invoice));

        assertThat(invoiceService.getById(1L)).isEqualTo(invoice);
    }

    @Test
    void getById_whenNotFound_throwsIllegalArgumentException() {
        when(invoiceRepository.findById(2L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> invoiceService.getById(2L));
    }

    @Test
    void delete_delegatesToRepository() {
        invoiceService.delete(1L);

        verify(invoiceRepository).deleteById(1L);
    }

    @Test
    void stornoInvoice_whenAlreadyStornired_throwsIllegalArgumentException() {
        invoice.setStornired(true);
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(invoice));

        assertThrows(IllegalArgumentException.class, () -> invoiceService.stornoInvoice(1L));
    }

    @Test
    void stornoInvoice_whenNotYetStornired_createsStornoInvoiceAndMarksOriginal() {
        invoice.setInvoiceNumber(INV_1);
        invoice.setBillingMethod(TRANSFER);
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(invoice));
        when(companyService.getNextFullInvoiceNumber()).thenReturn(INV_2);
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Registration registration = new Registration();
        registration.setId(7L);
        InvoiceRegistration originalIr = new InvoiceRegistration();
        originalIr.setInvoice(invoice);
        originalIr.setRegistration(registration);
        when(invoiceRegistrationRepository.findByInvoice(invoice)).thenReturn(List.of(originalIr));
        when(chargeableItemInvoiceHistoryRepository.findAllByInvoice(invoice)).thenReturn(List.of());
        when(chargedServiceInvoiceHistoryRepository.findAllByInvoice(invoice)).thenReturn(List.of());
        when(invoiceItemRepository.findAllByInvoice(invoice)).thenReturn(List.of());
        when(invoiceChargeRepository.findAllByInvoice(invoice)).thenReturn(List.of());

        Invoice result = invoiceService.stornoInvoice(1L);

        assertThat(result.getStorno()).isTrue();
        assertThat(result.getStornoInvoiceNumber()).isEqualTo(INV_1);
        assertThat(result.getInvoiceNumber()).isEqualTo(INV_2);
        assertThat(result.getBillingMethod()).isEqualTo(TRANSFER);
        assertThat(invoice.getStornired()).isTrue();

        ArgumentCaptor<InvoiceRegistration> irCaptor = ArgumentCaptor.forClass(InvoiceRegistration.class);
        verify(invoiceRegistrationRepository).save(irCaptor.capture());
        assertThat(irCaptor.getValue().getRegistration()).isEqualTo(registration);
        assertThat(irCaptor.getValue().getInvoice()).isEqualTo(result);
    }

    @Test
    void stornoInvoice_whenRegistrationNotFound_throwsIllegalArgumentException() {
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(invoice));
        when(companyService.getNextFullInvoiceNumber()).thenReturn(INV_2);
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(invoiceRegistrationRepository.findByInvoice(invoice)).thenReturn(List.of());

        assertThrows(IllegalArgumentException.class, () -> invoiceService.stornoInvoice(1L));
    }

    @Test
    void setPaymentDate_whenInvoiceRegistrationNotFound_throwsIllegalArgumentException() {
        when(invoiceRegistrationRepository.findByInvoiceId(1L)).thenReturn(Optional.empty());

        SetPaymentDateVM vm = new SetPaymentDateVM();
        vm.setId(1L);
        vm.setPaymentDate(LocalDate.now());

        assertThrows(IllegalArgumentException.class, () -> invoiceService.setPaymentDate(vm));
    }

    @Test
    void setPaymentDate_updatesDateOnEachChargeableItemTypeAndSavesToTheRightRepository() {
        InvoiceRegistration ir = new InvoiceRegistration();
        ir.setInvoice(invoice);
        when(invoiceRegistrationRepository.findByInvoiceId(1L)).thenReturn(Optional.of(ir));
        when(invoiceRegistrationRepository.save(ir)).thenReturn(ir);

        RegistrationRegistrationType rrt = mock(RegistrationRegistrationType.class);
        when(rrt.getChargeableItemType()).thenReturn(ChargeableItemType.REGISTRATION);
        RoomReservationRegistration rrr = mock(RoomReservationRegistration.class);
        when(rrr.getChargeableItemType()).thenReturn(ChargeableItemType.HOTEL);
        OrderedOptionalService oos = mock(OrderedOptionalService.class);
        when(oos.getChargeableItemType()).thenReturn(ChargeableItemType.OPTIONAL_SERVICE);

        ChargeableItemInvoiceHistory h1 = new ChargeableItemInvoiceHistory();
        h1.setChargeableItem(rrt);
        ChargeableItemInvoiceHistory h2 = new ChargeableItemInvoiceHistory();
        h2.setChargeableItem(rrr);
        ChargeableItemInvoiceHistory h3 = new ChargeableItemInvoiceHistory();
        h3.setChargeableItem(oos);
        when(chargeableItemInvoiceHistoryRepository.findAllByInvoice(invoice)).thenReturn(List.of(h1, h2, h3));

        SetPaymentDateVM vm = new SetPaymentDateVM();
        vm.setId(1L);
        LocalDate paymentDate = LocalDate.of(2026, 1, 15);
        vm.setPaymentDate(paymentDate);

        InvoiceDTO dto = invoiceService.setPaymentDate(vm);

        assertThat(dto.getDateOfPayment()).isEqualTo(paymentDate);
        verify(rrt).setDateOfGroupPayment(paymentDate);
        verify(rrr).setDateOfGroupPayment(paymentDate);
        verify(oos).setDateOfGroupPayment(paymentDate);
        verify(rrtRepository).save(rrt);
        verify(rrrRepository).save(rrr);
        verify(oosRepository).save(oos);
    }

    @Test
    void findAllByRegistrationId_mapsInvoiceRegistrationsToDtoWithPaymentDate() {
        InvoiceRegistration ir = new InvoiceRegistration();
        ir.setInvoice(invoice);
        LocalDate paymentDate = LocalDate.of(2026, 2, 1);
        ir.setDateOfPayment(paymentDate);
        when(invoiceRegistrationRepository.findByRegistrationIdOrderByIdDesc(5L)).thenReturn(List.of(ir));

        List<InvoiceDTO> result = invoiceService.findAllByRegistrationId(5L);

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().getDateOfPayment()).isEqualTo(paymentDate);
        assertThat(result.getFirst().getId()).isEqualTo(invoice.getId());
    }

    @Test
    void getInvoicedChargeableItemIds_excludesItemsOnlyInvoicedByStornoInvoices() {
        Invoice regularInvoice = new Invoice();
        regularInvoice.setId(10L);
        regularInvoice.setStorno(false);
        Invoice stornoInvoice = new Invoice();
        stornoInvoice.setId(11L);
        stornoInvoice.setStorno(true);

        RegistrationRegistrationType itemOnRegular = mock(RegistrationRegistrationType.class);
        when(itemOnRegular.getId()).thenReturn(100L);
        RegistrationRegistrationType itemOnStorno = mock(RegistrationRegistrationType.class);
        when(itemOnStorno.getId()).thenReturn(200L);

        ChargeableItemInvoiceHistory h1 = new ChargeableItemInvoiceHistory();
        h1.setInvoice(regularInvoice);
        h1.setChargeableItem(itemOnRegular);
        ChargeableItemInvoiceHistory h2 = new ChargeableItemInvoiceHistory();
        h2.setInvoice(stornoInvoice);
        h2.setChargeableItem(itemOnStorno);

        InvoiceRegistration ir = new InvoiceRegistration();
        ir.setInvoice(regularInvoice);
        when(invoiceRegistrationRepository.findByRegistrationId(5L)).thenReturn(List.of(ir));
        when(chargeableItemInvoiceHistoryRepository.findAllByInvoiceInOrderById(List.of(regularInvoice))).thenReturn(List.of(h1, h2));

        List<Long> result = invoiceService.getInvoicedChargeableItemIds(5L);

        assertThat(result).containsExactly(100L);
    }

    @Test
    void getInvoicedChargedServiceIds_excludesServicesOnlyInvoicedByStornoInvoices() {
        Invoice regularInvoice = new Invoice();
        regularInvoice.setId(10L);
        regularInvoice.setStorno(false);
        Invoice stornoInvoice = new Invoice();
        stornoInvoice.setId(11L);
        stornoInvoice.setStorno(true);

        ChargedService serviceOnRegular = new ChargedService();
        serviceOnRegular.setId(100L);
        ChargedService serviceOnStorno = new ChargedService();
        serviceOnStorno.setId(200L);

        ChargedServiceInvoiceHistory h1 = new ChargedServiceInvoiceHistory();
        h1.setInvoice(regularInvoice);
        h1.setChargedService(serviceOnRegular);
        ChargedServiceInvoiceHistory h2 = new ChargedServiceInvoiceHistory();
        h2.setInvoice(stornoInvoice);
        h2.setChargedService(serviceOnStorno);

        InvoiceRegistration ir = new InvoiceRegistration();
        ir.setInvoice(regularInvoice);
        when(invoiceRegistrationRepository.findByRegistrationId(5L)).thenReturn(List.of(ir));
        when(chargedServiceInvoiceHistoryRepository.findAllByInvoiceInOrderById(List.of(regularInvoice))).thenReturn(List.of(h1, h2));

        List<Long> result = invoiceService.getInvoicedChargedServiceIds(5L);

        assertThat(result).containsExactly(100L);
    }
}
