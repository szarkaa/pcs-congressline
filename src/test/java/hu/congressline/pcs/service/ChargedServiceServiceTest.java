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

import hu.congressline.pcs.domain.ChargeableItem;
import hu.congressline.pcs.domain.ChargedService;
import hu.congressline.pcs.domain.ChargedServiceInvoiceHistory;
import hu.congressline.pcs.domain.Congress;
import hu.congressline.pcs.domain.Invoice;
import hu.congressline.pcs.domain.Registration;
import hu.congressline.pcs.domain.RegistrationRegistrationType;
import hu.congressline.pcs.domain.enumeration.ChargeableItemType;
import hu.congressline.pcs.domain.enumeration.ChargedServicePaymentMode;
import hu.congressline.pcs.repository.ChargeableItemRepository;
import hu.congressline.pcs.repository.ChargedServiceInvoiceHistoryRepository;
import hu.congressline.pcs.repository.ChargedServiceRepository;
import hu.congressline.pcs.repository.RegistrationRepository;
import hu.congressline.pcs.web.rest.vm.ChargedServiceVM;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ChargedServiceServiceTest {

    private static final BigDecimal TEN = new BigDecimal("10.00");

    @Mock
    private RegistrationRepository registrationRepository;
    @Mock
    private ChargedServiceRepository repository;
    @Mock
    private ChargedServiceInvoiceHistoryRepository csihRepository;
    @Mock
    private ChargeableItemRepository chargeableItemRepository;

    @InjectMocks
    private ChargedServiceService chargedServiceService;

    private Registration registration;

    @BeforeEach
    void setUp() {
        registration = new Registration();
        registration.setId(5L);
    }

    @Test
    void save_entity_delegatesToRepository() {
        ChargedService chargedService = new ChargedService();
        when(repository.save(chargedService)).thenReturn(chargedService);

        assertThat(chargedServiceService.save(chargedService)).isEqualTo(chargedService);
    }

    @Test
    void save_fromViewModel_whenNew_resolvesChargeableItemAndRegistration() {
        ChargedServiceVM viewModel = new ChargedServiceVM();
        viewModel.setPaymentMode(ChargedServicePaymentMode.CASH);
        viewModel.setPaymentType(ChargeableItemType.REGISTRATION);
        viewModel.setDateOfPayment(LocalDate.now());
        viewModel.setAmount(TEN);
        viewModel.setRegistrationId(5L);
        viewModel.setChargeableItemId(99L);

        ChargeableItem item = mock(RegistrationRegistrationType.class);
        when(chargeableItemRepository.findById(99L)).thenReturn(Optional.of(item));
        when(registrationRepository.findById(5L)).thenReturn(Optional.of(registration));
        when(repository.save(any(ChargedService.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ChargedService result = chargedServiceService.save(viewModel);

        assertThat(result.getChargeableItem()).isEqualTo(item);
        assertThat(result.getRegistration()).isEqualTo(registration);
        assertThat(result.getAmount()).isEqualTo(TEN);
    }

    @Test
    void save_fromViewModel_whenUpdatingExisting_doesNotLookUpRegistrationAgain() {
        ChargedService existing = new ChargedService();
        existing.setId(42L);
        existing.setRegistration(registration);
        when(repository.findById(42L)).thenReturn(Optional.of(existing));
        when(repository.save(any(ChargedService.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ChargedServiceVM viewModel = new ChargedServiceVM();
        viewModel.setId(42L);
        viewModel.setPaymentMode(ChargedServicePaymentMode.CASH);
        viewModel.setPaymentType(ChargeableItemType.REGISTRATION);
        viewModel.setDateOfPayment(LocalDate.now());
        viewModel.setAmount(new BigDecimal("20.00"));
        viewModel.setRegistrationId(5L);

        chargedServiceService.save(viewModel);

        verify(registrationRepository, never()).findById(anyLong());
    }

    @Test
    void findAllByRegistrationId_delegatesToRepository() {
        List<ChargedService> expected = List.of(new ChargedService());
        when(repository.findAllByRegistrationId(5L)).thenReturn(expected);

        assertThat(chargedServiceService.findAllByRegistrationId(5L)).isEqualTo(expected);
    }

    @Test
    void findAllByCongress_delegatesToRepository() {
        Congress congress = new Congress();
        congress.setId(1L);
        List<ChargedService> expected = List.of(new ChargedService());
        when(repository.findAllByRegistrationCongress(congress)).thenReturn(expected);

        assertThat(chargedServiceService.findAllByCongress(congress)).isEqualTo(expected);
    }

    @Test
    void getById_whenNotFound_throwsIllegalArgumentException() {
        when(repository.findById(404L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> chargedServiceService.getById(404L));
    }

    @Test
    void delete_whenLastInvoiceHistoryIsStorno_deletesHistoryTooThenTheServiceItself() {
        Invoice stornoInvoice = new Invoice();
        stornoInvoice.setStorno(true);
        ChargedServiceInvoiceHistory lastHistory = new ChargedServiceInvoiceHistory();
        lastHistory.setInvoice(stornoInvoice);
        when(csihRepository.findAllByChargedServiceIdOrderByIdDesc(1L)).thenReturn(List.of(lastHistory));

        chargedServiceService.delete(1L);

        verify(csihRepository).deleteAllInBatch(List.of(lastHistory));
        verify(repository).deleteById(1L);
    }

    @Test
    void delete_whenLastInvoiceHistoryIsNotStorno_keepsHistoryAndOnlyDeletesTheServiceItself() {
        Invoice regularInvoice = new Invoice();
        regularInvoice.setStorno(false);
        ChargedServiceInvoiceHistory lastHistory = new ChargedServiceInvoiceHistory();
        lastHistory.setInvoice(regularInvoice);
        when(csihRepository.findAllByChargedServiceIdOrderByIdDesc(1L)).thenReturn(List.of(lastHistory));

        chargedServiceService.delete(1L);

        verify(csihRepository, never()).deleteAllInBatch(anyList());
        verify(repository).deleteById(1L);
    }

    @Test
    void delete_whenNoInvoiceHistory_onlyDeletesTheServiceItself() {
        when(csihRepository.findAllByChargedServiceIdOrderByIdDesc(1L)).thenReturn(List.of());

        chargedServiceService.delete(1L);

        verify(csihRepository, never()).deleteAllInBatch(anyList());
        verify(repository).deleteById(1L);
    }

    @Test
    void deleteAllByRegistrationId_deletesEveryChargedServiceOfTheRegistration() {
        ChargedService first = new ChargedService();
        first.setId(1L);
        ChargedService second = new ChargedService();
        second.setId(2L);
        when(repository.findAllByRegistrationId(5L)).thenReturn(List.of(first, second));
        when(csihRepository.findAllByChargedServiceIdOrderByIdDesc(anyLong())).thenReturn(List.of());

        chargedServiceService.deleteAllByRegistrationId(5L);

        verify(repository).deleteById(1L);
        verify(repository).deleteById(2L);
        verify(repository, times(2)).deleteById(anyLong());
    }
}
