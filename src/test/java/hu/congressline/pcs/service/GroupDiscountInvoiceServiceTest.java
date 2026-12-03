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

import hu.congressline.pcs.domain.GroupDiscountInvoiceHistory;
import hu.congressline.pcs.domain.Invoice;
import hu.congressline.pcs.domain.InvoicePayingGroup;
import hu.congressline.pcs.domain.OrderedOptionalService;
import hu.congressline.pcs.domain.PayingGroup;
import hu.congressline.pcs.domain.RegistrationRegistrationType;
import hu.congressline.pcs.domain.RoomReservationRegistration;
import hu.congressline.pcs.domain.enumeration.ChargeableItemType;
import hu.congressline.pcs.repository.CountryRepository;
import hu.congressline.pcs.repository.GroupDiscountInvoiceHistoryRepository;
import hu.congressline.pcs.repository.InvoiceItemRepository;
import hu.congressline.pcs.repository.InvoicePayingGroupRepository;
import hu.congressline.pcs.repository.InvoiceRepository;
import hu.congressline.pcs.repository.OrderedOptionalServiceRepository;
import hu.congressline.pcs.repository.RegistrationRegistrationTypeRepository;
import hu.congressline.pcs.repository.RoomReservationRegistrationRepository;
import hu.congressline.pcs.web.rest.vm.SetPaymentDateVM;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class GroupDiscountInvoiceServiceTest {

    private static final String INV_1 = "GINV-1";
    private static final String INV_2 = "GINV-2";

    @Mock
    private CompanyService companyService;
    @Mock
    private GroupDiscountInvoiceHistoryRepository groupDiscountInvoiceHistoryRepository;
    @Mock
    private RegistrationRegistrationTypeRepository rrtRepository;
    @Mock
    private OrderedOptionalServiceRepository oosRepository;
    @Mock
    private RoomReservationRegistrationRepository rrrRepository;
    @Mock
    private InvoiceRepository invoiceRepository;
    @Mock
    private InvoicePayingGroupRepository invoicePayingGroupRepository;
    @Mock
    private InvoiceItemRepository invoiceItemRepository;
    @Mock
    private DiscountService discountService;
    @Mock
    private PriceService priceService;
    @Mock
    private CurrencyService currencyService;
    @Mock
    private CountryRepository countyRepository;

    @InjectMocks
    private GroupDiscountInvoiceService groupDiscountInvoiceService;

    private Invoice invoice;

    @BeforeEach
    void setUp() {
        invoice = new Invoice();
        invoice.setId(1L);
        invoice.setInvoiceNumber(INV_1);
        invoice.setStornired(false);
    }

    @Test
    void stornoInvoice_whenInvoiceNotFound_throwsIllegalArgumentException() {
        when(invoiceRepository.findById(404L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> groupDiscountInvoiceService.stornoInvoice(404L));
    }

    @Test
    void stornoInvoice_whenAlreadyStornired_throwsIllegalArgumentException() {
        invoice.setStornired(true);
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(invoice));

        assertThrows(IllegalArgumentException.class, () -> groupDiscountInvoiceService.stornoInvoice(1L));
    }

    @Test
    void stornoInvoice_whenNotYetStornired_createsStornoInvoiceAndLinksThePayingGroup() {
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(invoice));
        when(companyService.getNextFullInvoiceNumber()).thenReturn(INV_2);
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PayingGroup payingGroup = new PayingGroup();
        payingGroup.setId(5L);
        InvoicePayingGroup originalIpg = new InvoicePayingGroup();
        originalIpg.setInvoice(invoice);
        originalIpg.setPayingGroup(payingGroup);
        when(invoicePayingGroupRepository.findByInvoiceId(1L)).thenReturn(Optional.of(originalIpg));
        when(groupDiscountInvoiceHistoryRepository.findAllByInvoice(invoice)).thenReturn(List.of());
        when(invoiceItemRepository.findAllByInvoice(invoice)).thenReturn(List.of());

        Invoice result = groupDiscountInvoiceService.stornoInvoice(1L);

        assertThat(result.getStorno()).isTrue();
        assertThat(result.getStornoInvoiceNumber()).isEqualTo(INV_1);
        assertThat(result.getInvoiceNumber()).isEqualTo(INV_2);
        assertThat(invoice.getStornired()).isTrue();

        ArgumentCaptor<InvoicePayingGroup> ipgCaptor = ArgumentCaptor.forClass(InvoicePayingGroup.class);
        verify(invoicePayingGroupRepository).save(ipgCaptor.capture());
        assertThat(ipgCaptor.getValue().getPayingGroup()).isEqualTo(payingGroup);
        assertThat(ipgCaptor.getValue().getInvoice()).isEqualTo(result);
    }

    @Test
    void stornoInvoice_whenPayingGroupLinkIsMissing_throwsIllegalArgumentException() {
        when(invoiceRepository.findById(1L)).thenReturn(Optional.of(invoice));
        when(companyService.getNextFullInvoiceNumber()).thenReturn(INV_2);
        when(invoiceRepository.save(any(Invoice.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(invoicePayingGroupRepository.findByInvoiceId(1L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> groupDiscountInvoiceService.stornoInvoice(1L));
    }

    @Test
    void setPaymentDate_updatesDateOnEachChargeableItemTypeAndSavesToTheRightRepository() {
        InvoicePayingGroup ipg = new InvoicePayingGroup();
        ipg.setInvoice(invoice);
        SetPaymentDateVM vm = new SetPaymentDateVM();
        vm.setId(1L);
        LocalDate paymentDate = LocalDate.of(2026, 3, 1);
        vm.setPaymentDate(paymentDate);
        when(invoicePayingGroupRepository.findById(1L)).thenReturn(Optional.of(ipg));
        when(invoicePayingGroupRepository.save(ipg)).thenReturn(ipg);

        RegistrationRegistrationType rrt = mock(RegistrationRegistrationType.class);
        when(rrt.getChargeableItemType()).thenReturn(ChargeableItemType.REGISTRATION);
        RoomReservationRegistration rrr = mock(RoomReservationRegistration.class);
        when(rrr.getChargeableItemType()).thenReturn(ChargeableItemType.HOTEL);
        OrderedOptionalService oos = mock(OrderedOptionalService.class);
        when(oos.getChargeableItemType()).thenReturn(ChargeableItemType.OPTIONAL_SERVICE);

        GroupDiscountInvoiceHistory h1 = new GroupDiscountInvoiceHistory();
        h1.setChargeableItem(rrt);
        GroupDiscountInvoiceHistory h2 = new GroupDiscountInvoiceHistory();
        h2.setChargeableItem(rrr);
        GroupDiscountInvoiceHistory h3 = new GroupDiscountInvoiceHistory();
        h3.setChargeableItem(oos);
        when(groupDiscountInvoiceHistoryRepository.findAllByInvoice(invoice)).thenReturn(List.of(h1, h2, h3));

        groupDiscountInvoiceService.setPaymentDate(vm);

        verify(rrt).setDateOfGroupPayment(paymentDate);
        verify(rrr).setDateOfGroupPayment(paymentDate);
        verify(oos).setDateOfGroupPayment(paymentDate);
        verify(rrtRepository).save(rrt);
        verify(rrrRepository).save(rrr);
        verify(oosRepository).save(oos);
    }

    @Test
    void setPaymentDate_whenNotFound_throwsIllegalArgumentException() {
        when(invoicePayingGroupRepository.findById(404L)).thenReturn(Optional.empty());

        SetPaymentDateVM vm = new SetPaymentDateVM();
        vm.setId(404L);
        vm.setPaymentDate(LocalDate.now());

        assertThrows(IllegalArgumentException.class, () -> groupDiscountInvoiceService.setPaymentDate(vm));
    }

    @Test
    void findOne_whenNotFound_returnsNull() {
        when(invoicePayingGroupRepository.findById(404L)).thenReturn(Optional.empty());

        assertThat(groupDiscountInvoiceService.findOne(404L)).isNull();
    }

    @Test
    void findInvoicePayingGroupByInvoiceId_whenNotFound_returnsNull() {
        when(invoicePayingGroupRepository.findByInvoiceId(404L)).thenReturn(Optional.empty());

        assertThat(groupDiscountInvoiceService.findInvoicePayingGroupByInvoiceId(404L)).isNull();
    }
}
