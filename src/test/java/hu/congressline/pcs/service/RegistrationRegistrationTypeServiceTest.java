package hu.congressline.pcs.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import hu.congressline.pcs.domain.ChargeableItemInvoiceHistory;
import hu.congressline.pcs.domain.Currency;
import hu.congressline.pcs.domain.GroupDiscountInvoiceHistory;
import hu.congressline.pcs.domain.Invoice;
import hu.congressline.pcs.domain.Registration;
import hu.congressline.pcs.domain.RegistrationRegistrationType;
import hu.congressline.pcs.domain.RegistrationType;
import hu.congressline.pcs.domain.enumeration.RegistrationTypeType;
import hu.congressline.pcs.repository.ChargeableItemInvoiceHistoryRepository;
import hu.congressline.pcs.repository.GroupDiscountInvoiceHistoryRepository;
import hu.congressline.pcs.repository.PayingGroupItemRepository;
import hu.congressline.pcs.repository.RegistrationRegistrationTypeRepository;
import hu.congressline.pcs.repository.RegistrationRepository;
import hu.congressline.pcs.repository.RegistrationTypeRepository;
import hu.congressline.pcs.web.rest.vm.RegistrationRegistrationTypeVM;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RegistrationRegistrationTypeServiceTest {

    private static final Long RRT_ID = 11L;
    private static final String HUF = "HUF";
    private static final BigDecimal FIRST_FEE = new BigDecimal("100");
    private static final BigDecimal SECOND_FEE = new BigDecimal("150");
    private static final BigDecimal THIRD_FEE = new BigDecimal("200");

    @Mock
    private RegistrationRegistrationTypeRepository repository;
    @Mock
    private RegistrationTypeRepository rtRepository;
    @Mock
    private RegistrationRepository registrationRepository;
    @Mock
    private PayingGroupItemRepository pgiRepository;
    @Mock
    private ChargeableItemInvoiceHistoryRepository ciihRepository;
    @Mock
    private GroupDiscountInvoiceHistoryRepository gdihRepository;

    private RegistrationRegistrationTypeService service;

    @BeforeEach
    void setUp() {
        service = new RegistrationRegistrationTypeService(repository, rtRepository, registrationRepository, pgiRepository, ciihRepository, gdihRepository);
    }

    private RegistrationType registrationTypeWithDeadlines() {
        RegistrationType registrationType = new RegistrationType();
        Currency currency = new Currency();
        currency.setCurrency(HUF);
        registrationType.setCurrency(currency);
        registrationType.setRegistrationType(RegistrationTypeType.REGISTRATION_FEE);
        registrationType.setFirstRegFee(FIRST_FEE);
        registrationType.setFirstDeadline(LocalDate.of(2026, 1, 1));
        registrationType.setSecondRegFee(SECOND_FEE);
        registrationType.setSecondDeadline(LocalDate.of(2026, 2, 1));
        registrationType.setThirdRegFee(THIRD_FEE);
        return registrationType;
    }

    @Test
    void calculateRegFee_beforeFirstDeadline_returnsFirstRegFee() {
        RegistrationType registrationType = registrationTypeWithDeadlines();

        BigDecimal result = service.calculateRegFee(registrationType, LocalDate.of(2025, 12, 1));

        assertThat(result).isEqualTo(FIRST_FEE);
    }

    @Test
    void calculateRegFee_afterFirstDeadline_returnsSecondRegFee() {
        RegistrationType registrationType = registrationTypeWithDeadlines();

        BigDecimal result = service.calculateRegFee(registrationType, LocalDate.of(2026, 1, 15));

        assertThat(result).isEqualTo(SECOND_FEE);
    }

    @Test
    void calculateRegFee_afterSecondDeadline_returnsThirdRegFee() {
        RegistrationType registrationType = registrationTypeWithDeadlines();

        BigDecimal result = service.calculateRegFee(registrationType, LocalDate.of(2026, 3, 1));

        assertThat(result).isEqualTo(THIRD_FEE);
    }

    @Test
    void calculateRegFee_withoutDeadlines_returnsFirstRegFee() {
        RegistrationType registrationType = new RegistrationType();
        Currency currency = new Currency();
        currency.setCurrency(HUF);
        registrationType.setCurrency(currency);
        registrationType.setFirstRegFee(FIRST_FEE);

        BigDecimal result = service.calculateRegFee(registrationType, LocalDate.of(2030, 1, 1));

        assertThat(result).isEqualTo(FIRST_FEE);
    }

    @Test
    void calculateRegFee_onRrt_setsRegFeeCurrencyAndAccPeopleForNonAccompanyingType() {
        RegistrationType registrationType = registrationTypeWithDeadlines();
        Registration registration = new Registration();
        registration.setDateOfApp(LocalDate.of(2025, 12, 1));
        RegistrationRegistrationType rrt = new RegistrationRegistrationType();
        rrt.setRegistrationType(registrationType);
        rrt.setRegistration(registration);

        service.calculateRegFee(rrt);

        assertThat(rrt.getRegFee()).isEqualTo(FIRST_FEE);
        assertThat(rrt.getCurrency()).isEqualTo(HUF);
        assertThat(rrt.getAccPeople()).isEqualTo(1);
    }

    @Test
    void calculateRegFee_onRrt_forAccompanyingFeeType_doesNotSetAccPeople() {
        RegistrationType registrationType = registrationTypeWithDeadlines();
        registrationType.setRegistrationType(RegistrationTypeType.ACCOMPANYING_FEE);
        Registration registration = new Registration();
        registration.setDateOfApp(LocalDate.of(2025, 12, 1));
        RegistrationRegistrationType rrt = new RegistrationRegistrationType();
        rrt.setRegistrationType(registrationType);
        rrt.setRegistration(registration);

        service.calculateRegFee(rrt);

        assertThat(rrt.getAccPeople()).isNull();
    }

    @Test
    void calculateRegFeeByRegistrationTypeId_buildsTransientRrtWithTodaysDate() {
        Registration registration = new Registration();
        registration.setDateOfApp(LocalDate.of(2025, 12, 1));
        when(registrationRepository.findById(5L)).thenReturn(Optional.of(registration));
        RegistrationType registrationType = registrationTypeWithDeadlines();
        when(rtRepository.findById(6L)).thenReturn(Optional.of(registrationType));

        RegistrationRegistrationType result = service.calculateRegFeeByRegistrationTypeId(5L, 6L);

        assertThat(result.getRegFee()).isEqualTo(FIRST_FEE);
        assertThat(result.getCreatedDate()).isEqualTo(LocalDate.now());
    }

    @Test
    void save_fromViewModel_whenNew_resolvesRegistrationTypeAndRegistration() {
        RegistrationType registrationType = registrationTypeWithDeadlines();
        registrationType.setId(6L);
        Registration registration = new Registration();
        registration.setId(5L);
        registration.setDateOfApp(LocalDate.of(2025, 12, 1));
        when(rtRepository.findById(6L)).thenReturn(Optional.of(registrationType));
        when(registrationRepository.findById(5L)).thenReturn(Optional.of(registration));
        when(repository.save(any(RegistrationRegistrationType.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RegistrationRegistrationTypeVM viewModel = new RegistrationRegistrationTypeVM();
        viewModel.setRegistrationTypeId(6L);
        viewModel.setRegistrationId(5L);

        RegistrationRegistrationType result = service.save(viewModel);

        assertThat(result.getRegistrationType()).isEqualTo(registrationType);
        assertThat(result.getRegistration()).isEqualTo(registration);
        assertThat(result.getRegFee()).isEqualTo(FIRST_FEE);
    }

    @Test
    void save_fromViewModel_whenRegistrationNotFound_throws() {
        RegistrationType registrationType = registrationTypeWithDeadlines();
        registrationType.setId(6L);
        when(rtRepository.findById(6L)).thenReturn(Optional.of(registrationType));
        when(registrationRepository.findById(5L)).thenReturn(Optional.empty());

        RegistrationRegistrationTypeVM viewModel = new RegistrationRegistrationTypeVM();
        viewModel.setRegistrationTypeId(6L);
        viewModel.setRegistrationId(5L);

        assertThrows(IllegalArgumentException.class, () -> service.save(viewModel));
    }

    @Test
    void getById_whenNotFound_throwsIllegalArgumentException() {
        when(repository.findById(404L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> service.getById(404L));
    }

    @Test
    void delete_whenNoInvoiceHistory_onlyDeletesTheItem() {
        when(ciihRepository.findAllByChargeableItemIdOrderByIdDesc(RRT_ID)).thenReturn(List.of());
        when(gdihRepository.findAllByChargeableItemIdOrderByIdDesc(RRT_ID)).thenReturn(List.of());

        service.delete(RRT_ID);

        verify(ciihRepository, never()).deleteAll(any());
        verify(gdihRepository, never()).deleteAll(any());
        verify(repository).deleteById(RRT_ID);
    }

    @Test
    void delete_whenLastInvoiceIsStorno_deletesInvoiceHistory() {
        Invoice stornoInvoice = new Invoice();
        stornoInvoice.setStorno(true);
        ChargeableItemInvoiceHistory history = new ChargeableItemInvoiceHistory();
        history.setInvoice(stornoInvoice);
        when(ciihRepository.findAllByChargeableItemIdOrderByIdDesc(RRT_ID)).thenReturn(List.of(history));
        when(gdihRepository.findAllByChargeableItemIdOrderByIdDesc(RRT_ID)).thenReturn(List.of());

        service.delete(RRT_ID);

        verify(ciihRepository).deleteAll(List.of(history));
    }

    @Test
    void delete_whenLastInvoiceIsNotStorno_keepsInvoiceHistory() {
        Invoice regularInvoice = new Invoice();
        regularInvoice.setStorno(false);
        ChargeableItemInvoiceHistory history = new ChargeableItemInvoiceHistory();
        history.setInvoice(regularInvoice);
        when(ciihRepository.findAllByChargeableItemIdOrderByIdDesc(RRT_ID)).thenReturn(List.of(history));
        when(gdihRepository.findAllByChargeableItemIdOrderByIdDesc(RRT_ID)).thenReturn(List.of());

        service.delete(RRT_ID);

        verify(ciihRepository, never()).deleteAll(any());
    }

    @Test
    void delete_whenLastGroupInvoiceIsStorno_deletesGroupInvoiceHistory() {
        when(ciihRepository.findAllByChargeableItemIdOrderByIdDesc(RRT_ID)).thenReturn(List.of());
        Invoice stornoInvoice = new Invoice();
        stornoInvoice.setStorno(true);
        GroupDiscountInvoiceHistory groupHistory = new GroupDiscountInvoiceHistory();
        groupHistory.setInvoice(stornoInvoice);
        when(gdihRepository.findAllByChargeableItemIdOrderByIdDesc(RRT_ID)).thenReturn(List.of(groupHistory));

        service.delete(RRT_ID);

        verify(gdihRepository).deleteAll(List.of(groupHistory));
    }
}
