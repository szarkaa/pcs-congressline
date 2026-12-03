package hu.congressline.pcs.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;
import java.util.Optional;

import hu.congressline.pcs.domain.ChargeableItemInvoiceHistory;
import hu.congressline.pcs.domain.GroupDiscountInvoiceHistory;
import hu.congressline.pcs.domain.Invoice;
import hu.congressline.pcs.domain.OptionalService;
import hu.congressline.pcs.domain.OrderedOptionalService;
import hu.congressline.pcs.domain.Registration;
import hu.congressline.pcs.repository.ChargeableItemInvoiceHistoryRepository;
import hu.congressline.pcs.repository.GroupDiscountInvoiceHistoryRepository;
import hu.congressline.pcs.repository.OnlineRegistrationOptionalServiceRepository;
import hu.congressline.pcs.repository.OptionalServiceRepository;
import hu.congressline.pcs.repository.OrderedOptionalServiceRepository;
import hu.congressline.pcs.repository.PayingGroupItemRepository;
import hu.congressline.pcs.repository.RegistrationRepository;
import hu.congressline.pcs.web.rest.vm.OrderedOptionalServiceVM;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class OrderedOptionalServiceServiceTest {

    private static final Long OOS_ID = 15L;

    @Mock
    private OrderedOptionalServiceRepository repository;
    @Mock
    private OptionalServiceRepository optionalServiceRepository;
    @Mock
    private OnlineRegistrationOptionalServiceRepository orosRepository;
    @Mock
    private ChargeableItemInvoiceHistoryRepository ciihRepository;
    @Mock
    private GroupDiscountInvoiceHistoryRepository gdihRepository;
    @Mock
    private PayingGroupItemRepository pgiRepository;
    @Mock
    private RegistrationRepository registrationRepository;

    private OrderedOptionalServiceService service;

    @BeforeEach
    void setUp() {
        service = new OrderedOptionalServiceService(repository, optionalServiceRepository, orosRepository, ciihRepository, gdihRepository, pgiRepository,
            registrationRepository);
    }

    @Test
    void save_fromViewModel_whenNew_resolvesOptionalServiceAndRegistration() {
        OrderedOptionalServiceVM viewModel = new OrderedOptionalServiceVM();
        viewModel.setOptionalServiceId(1L);
        viewModel.setParticipant(2);
        viewModel.setRegistrationId(5L);

        OptionalService optionalService = new OptionalService();
        optionalService.setId(1L);
        Registration registration = new Registration();
        registration.setId(5L);
        when(optionalServiceRepository.findById(1L)).thenReturn(Optional.of(optionalService));
        when(registrationRepository.findById(5L)).thenReturn(Optional.of(registration));
        when(repository.save(any(OrderedOptionalService.class))).thenAnswer(invocation -> invocation.getArgument(0));

        OrderedOptionalService result = service.save(viewModel);

        assertThat(result.getOptionalService()).isEqualTo(optionalService);
        assertThat(result.getRegistration()).isEqualTo(registration);
    }

    @Test
    void save_fromViewModel_whenRegistrationNotFound_throws() {
        OrderedOptionalServiceVM viewModel = new OrderedOptionalServiceVM();
        viewModel.setOptionalServiceId(1L);
        viewModel.setParticipant(2);
        viewModel.setRegistrationId(5L);
        when(registrationRepository.findById(5L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> service.save(viewModel));
    }

    @Test
    void getById_whenNotFound_throwsIllegalArgumentException() {
        when(repository.findById(404L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> service.getById(404L));
    }

    @Test
    void getOptionalServiceTotalReservationNumber_sumsBothRepositories() {
        when(repository.getOptionalServiceTotalReservationNumber(OOS_ID)).thenReturn(3);
        when(orosRepository.countOrderedOptionalServiceParticipants(OOS_ID)).thenReturn(4);

        assertThat(service.getOptionalServiceTotalReservationNumber(OOS_ID)).isEqualTo(7);
    }

    @Test
    void delete_whenNoInvoiceHistory_onlyDeletesTheItem() {
        OrderedOptionalService oos = new OrderedOptionalService();
        oos.setId(OOS_ID);
        when(repository.findById(OOS_ID)).thenReturn(Optional.of(oos));
        when(ciihRepository.findAllByChargeableItemIdOrderByIdDesc(OOS_ID)).thenReturn(List.of());
        when(gdihRepository.findAllByChargeableItemIdOrderByIdDesc(OOS_ID)).thenReturn(List.of());

        service.delete(OOS_ID);

        verify(ciihRepository, never()).deleteAll(any());
        verify(gdihRepository, never()).deleteAll(any());
        verify(repository).delete(oos);
    }

    @Test
    void delete_whenLastInvoiceIsStorno_deletesInvoiceHistory() {
        OrderedOptionalService oos = new OrderedOptionalService();
        oos.setId(OOS_ID);
        when(repository.findById(OOS_ID)).thenReturn(Optional.of(oos));

        Invoice stornoInvoice = new Invoice();
        stornoInvoice.setStorno(true);
        ChargeableItemInvoiceHistory history = new ChargeableItemInvoiceHistory();
        history.setInvoice(stornoInvoice);
        when(ciihRepository.findAllByChargeableItemIdOrderByIdDesc(OOS_ID)).thenReturn(List.of(history));
        when(gdihRepository.findAllByChargeableItemIdOrderByIdDesc(OOS_ID)).thenReturn(List.of());

        service.delete(OOS_ID);

        verify(ciihRepository).deleteAll(List.of(history));
    }

    @Test
    void delete_whenLastGroupInvoiceIsStorno_deletesGroupInvoiceHistory() {
        OrderedOptionalService oos = new OrderedOptionalService();
        oos.setId(OOS_ID);
        when(repository.findById(OOS_ID)).thenReturn(Optional.of(oos));
        when(ciihRepository.findAllByChargeableItemIdOrderByIdDesc(OOS_ID)).thenReturn(List.of());

        Invoice stornoInvoice = new Invoice();
        stornoInvoice.setStorno(true);
        GroupDiscountInvoiceHistory groupHistory = new GroupDiscountInvoiceHistory();
        groupHistory.setInvoice(stornoInvoice);
        when(gdihRepository.findAllByChargeableItemIdOrderByIdDesc(OOS_ID)).thenReturn(List.of(groupHistory));

        service.delete(OOS_ID);

        verify(gdihRepository).deleteAll(List.of(groupHistory));
    }

    @Test
    void deleteAllByRegistrationId_delegatesToRepository() {
        service.deleteAllByRegistrationId(5L);

        verify(repository).deleteAllByRegistrationId(5L);
    }
}
