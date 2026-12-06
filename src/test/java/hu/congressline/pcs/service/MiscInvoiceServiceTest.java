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
import java.util.List;
import java.util.Optional;

import hu.congressline.pcs.domain.Congress;
import hu.congressline.pcs.domain.Invoice;
import hu.congressline.pcs.domain.InvoiceCongress;
import hu.congressline.pcs.domain.InvoiceItem;
import hu.congressline.pcs.domain.MiscInvoiceItem;
import hu.congressline.pcs.repository.BankAccountRepository;
import hu.congressline.pcs.repository.CountryRepository;
import hu.congressline.pcs.repository.InvoiceCongressRepository;
import hu.congressline.pcs.repository.InvoiceItemRepository;
import hu.congressline.pcs.repository.MiscInvoiceItemRepository;
import hu.congressline.pcs.web.rest.vm.SetPaymentDateVM;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class MiscInvoiceServiceTest {

    private static final String INV_1 = "MINV-1";
    private static final String INV_2 = "MINV-2";

    @Mock
    private InvoiceService invoiceService;
    @Mock
    private CompanyService companyService;
    @Mock
    private MiscInvoiceItemRepository miscInvoiceItemRepository;
    @Mock
    private InvoiceCongressRepository invoiceCongressRepository;
    @Mock
    private PriceService priceService;
    @Mock
    private CurrencyService currencyService;
    @Mock
    private InvoiceItemRepository invoiceItemRepository;
    @Mock
    private CountryRepository countyRepository;
    @Mock
    private BankAccountRepository bankAccountRepository;
    @Mock
    private CongressService congressService;
    @Mock
    private MiscServiceService miscServiceService;
    @Mock
    private WorkplaceService workplaceService;

    @InjectMocks
    private MiscInvoiceService miscInvoiceService;

    private Invoice invoice;

    @BeforeEach
    void setUp() {
        invoice = new Invoice();
        invoice.setId(1L);
        invoice.setInvoiceNumber(INV_1);
        invoice.setStornired(false);
    }

    @Test
    void stornoInvoice_whenAlreadyStornired_throwsIllegalArgumentException() {
        invoice.setStornired(true);
        when(invoiceService.getById(1L)).thenReturn(invoice);

        assertThrows(IllegalArgumentException.class, () -> miscInvoiceService.stornoInvoice(1L));
    }

    @Test
    void stornoInvoice_whenNotYetStornired_createsStornoInvoiceAndCopiesItems() {
        when(invoiceService.getById(1L)).thenReturn(invoice);
        when(companyService.getNextFullInvoiceNumber()).thenReturn(INV_2);
        when(invoiceService.save(any(Invoice.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Congress congress = new Congress();
        congress.setId(7L);
        InvoiceCongress originalIc = new InvoiceCongress();
        originalIc.setInvoice(invoice);
        originalIc.setCongress(congress);
        when(invoiceCongressRepository.findByInvoice(invoice)).thenReturn(List.of(originalIc));
        when(invoiceCongressRepository.save(any(InvoiceCongress.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(miscInvoiceItemRepository.findAllByInvoice(invoice)).thenReturn(List.of());
        when(invoiceItemRepository.findAllByInvoice(invoice)).thenReturn(List.of());

        InvoiceCongress result = miscInvoiceService.stornoInvoice(1L);

        assertThat(result.getCongress()).isEqualTo(congress);
        assertThat(result.getInvoice().getStorno()).isTrue();
        assertThat(result.getInvoice().getStornoInvoiceNumber()).isEqualTo(INV_1);
        assertThat(result.getInvoice().getInvoiceNumber()).isEqualTo(INV_2);
        assertThat(invoice.getStornired()).isTrue();
    }

    @Test
    void stornoInvoice_copiesEachMiscInvoiceItemAndInvoiceItemToTheNewInvoice() {
        when(invoiceService.getById(1L)).thenReturn(invoice);
        when(companyService.getNextFullInvoiceNumber()).thenReturn(INV_2);
        when(invoiceService.save(any(Invoice.class))).thenAnswer(invocation -> invocation.getArgument(0));

        InvoiceCongress originalIc = new InvoiceCongress();
        originalIc.setInvoice(invoice);
        when(invoiceCongressRepository.findByInvoice(invoice)).thenReturn(List.of(originalIc));
        when(invoiceCongressRepository.save(any(InvoiceCongress.class))).thenAnswer(invocation -> invocation.getArgument(0));

        MiscInvoiceItem oldItem = new MiscInvoiceItem();
        oldItem.setItemQuantity(2);
        when(miscInvoiceItemRepository.findAllByInvoice(invoice)).thenReturn(List.of(oldItem));

        InvoiceItem invoiceItem = new InvoiceItem();
        invoiceItem.setInvoice(invoice);
        invoiceItem.setTotal(BigDecimal.TEN);
        when(invoiceItemRepository.findAllByInvoice(invoice)).thenReturn(List.of(invoiceItem));

        miscInvoiceService.stornoInvoice(1L);

        verify(miscInvoiceItemRepository, times(1)).save(any(MiscInvoiceItem.class));
        verify(invoiceItemRepository, times(1)).save(any(InvoiceItem.class));
    }

    @Test
    void setPaymentDate_whenInvoiceCongressNotFound_throwsIllegalArgumentException() {
        when(invoiceCongressRepository.findById(404L)).thenReturn(Optional.empty());

        SetPaymentDateVM vm = new SetPaymentDateVM();
        vm.setId(404L);
        vm.setPaymentDate(LocalDate.now());

        assertThrows(IllegalArgumentException.class, () -> miscInvoiceService.setPaymentDate(vm));
    }

    @Test
    void setPaymentDate_updatesEveryMiscInvoiceItemOfTheInvoice() {
        InvoiceCongress ic = new InvoiceCongress();
        ic.setInvoice(invoice);
        when(invoiceCongressRepository.findById(1L)).thenReturn(Optional.of(ic));
        when(invoiceCongressRepository.save(ic)).thenReturn(ic);

        MiscInvoiceItem item1 = new MiscInvoiceItem();
        MiscInvoiceItem item2 = new MiscInvoiceItem();
        when(miscInvoiceItemRepository.findAllByInvoice(invoice)).thenReturn(List.of(item1, item2));

        SetPaymentDateVM vm = new SetPaymentDateVM();
        vm.setId(1L);
        LocalDate paymentDate = LocalDate.of(2026, 4, 1);
        vm.setPaymentDate(paymentDate);

        miscInvoiceService.setPaymentDate(vm);

        assertThat(item1.getDateOfPayment()).isEqualTo(paymentDate);
        assertThat(item2.getDateOfPayment()).isEqualTo(paymentDate);
        verify(miscInvoiceItemRepository).saveAll(List.of(item1, item2));
    }

    @Test
    void findByCongressId_delegatesToRepository() {
        List<InvoiceCongress> expected = List.of(new InvoiceCongress());
        when(invoiceCongressRepository.findByCongressId(3L)).thenReturn(expected);

        assertThat(miscInvoiceService.findByCongressId(3L)).isEqualTo(expected);
    }

    @Test
    void findInvoiceCongressByInvoiceId_delegatesToRepository() {
        InvoiceCongress expected = new InvoiceCongress();
        when(invoiceCongressRepository.findByInvoiceId(1L)).thenReturn(expected);

        assertThat(miscInvoiceService.findInvoiceCongressByInvoiceId(1L)).isEqualTo(expected);
    }

    @Test
    void findItems_delegatesToInvoiceItemRepositoryUsingTheInvoiceCongressInvoice() {
        InvoiceCongress ic = new InvoiceCongress();
        ic.setInvoice(invoice);
        when(invoiceCongressRepository.findById(1L)).thenReturn(Optional.of(ic));
        List<InvoiceItem> expected = List.of(new InvoiceItem());
        when(invoiceItemRepository.findAllByInvoice(invoice)).thenReturn(expected);

        assertThat(miscInvoiceService.findItems(1L)).isEqualTo(expected);
    }

    @Test
    void getById_whenNotFound_throwsIllegalArgumentException() {
        when(invoiceCongressRepository.findById(404L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> miscInvoiceService.getById(404L));
    }
}
