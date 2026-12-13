package hu.congressline.pcs.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import hu.congressline.pcs.config.ApplicationProperties;
import hu.congressline.pcs.domain.AccPeopleOnline;
import hu.congressline.pcs.domain.Congress;
import hu.congressline.pcs.domain.OnlineRegConfig;
import hu.congressline.pcs.domain.OnlineRegDiscountCode;
import hu.congressline.pcs.domain.OnlineRegistration;
import hu.congressline.pcs.domain.OnlineRegistrationOptionalService;
import hu.congressline.pcs.domain.OnlineRegistrationRegistrationType;
import hu.congressline.pcs.domain.OptionalService;
import hu.congressline.pcs.domain.Registration;
import hu.congressline.pcs.domain.RegistrationType;
import hu.congressline.pcs.domain.Room;
import hu.congressline.pcs.domain.enumeration.ChargeableItemType;
import hu.congressline.pcs.repository.AccPeopleOnlineRepository;
import hu.congressline.pcs.repository.AccPeopleRepository;
import hu.congressline.pcs.repository.CongressRepository;
import hu.congressline.pcs.repository.CountryRepository;
import hu.congressline.pcs.repository.OnlineRegCustomQuestionRepository;
import hu.congressline.pcs.repository.OnlineRegDiscountCodeRepository;
import hu.congressline.pcs.repository.OnlineRegistrationCustomAnswerRepository;
import hu.congressline.pcs.repository.OnlineRegistrationOptionalServiceRepository;
import hu.congressline.pcs.repository.OnlineRegistrationRegistrationTypeRepository;
import hu.congressline.pcs.repository.OnlineRegistrationRepository;
import hu.congressline.pcs.repository.OptionalServiceRepository;
import hu.congressline.pcs.repository.OrderedOptionalServiceRepository;
import hu.congressline.pcs.repository.PaymentTransactionRepository;
import hu.congressline.pcs.repository.RegistrationTypeRepository;
import hu.congressline.pcs.repository.RoomReservationRegistrationRepository;
import hu.congressline.pcs.repository.RoomReservationRepository;
import hu.congressline.pcs.service.dto.OnlineRegDiscountCodeDTO;
import hu.congressline.pcs.service.dto.online.CongressDTO;
import hu.congressline.pcs.web.rest.vm.OnlineAccPeopleVM;
import hu.congressline.pcs.web.rest.vm.OnlineRegFilterVM;
import hu.congressline.pcs.web.rest.vm.OnlineRegRegTypeVM;
import hu.congressline.pcs.web.rest.vm.OnlineRegistrationVM;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class OnlineRegServiceTest {

    private static final String HUNDRED = "100";
    private static final String FORTY = "40";
    private static final String MISSING_UUID = "missing";
    private static final String CONGRESS_UUID = "abc";
    private static final String ACC_LAST_NAME = "Kovacs";

    @Mock
    private ApplicationProperties applicationProperties;
    @Mock
    private PaymentTransactionRepository paymentTransactionRepository;
    @Mock
    private OnlineRegistrationRepository onlineRegistrationRepository;
    @Mock
    private CongressRepository congressRepository;
    @Mock
    private RegistrationService registrationService;
    @Mock
    private RegistrationTypeRepository rtRepository;
    @Mock
    private RoomService roomService;
    @Mock
    private CongressService congressService;
    @Mock
    private OptionalServiceRepository osRepository;
    @Mock
    private OnlineRegCustomQuestionRepository onlineRegCustomQuestionRepository;
    @Mock
    private OrderedOptionalServiceRepository oosRepository;
    @Mock
    private RegistrationRegistrationTypeService rrtService;
    @Mock
    private OnlineRegistrationRepository repository;
    @Mock
    private OnlineRegistrationRegistrationTypeRepository orrtRepository;
    @Mock
    private OnlineRegistrationOptionalServiceRepository orosRepository;
    @Mock
    private OnlineRegistrationCustomAnswerRepository orcaRepository;
    @Mock
    private AccPeopleOnlineRepository accPeopleOnlineRepository;
    @Mock
    private AccPeopleRepository accPeopleRepository;
    @Mock
    private RoomReservationRepository rrRepository;
    @Mock
    private RoomReservationRegistrationRepository rrrRepository;
    @Mock
    private RoomReservationService rrService;
    @Mock
    private OptionalServiceService osService;
    @Mock
    private PcsFileService pcsFileService;
    @Mock
    private MailService mailService;
    @Mock
    private CompanyService companyService;
    @Mock
    private CountryRepository countryRepository;
    @Mock
    private WorkplaceService workplaceService;
    @Mock
    private ApplicationProperties properties;
    @Mock
    private OnlineRegDiscountCodeRepository discountCodeRepository;
    @Mock
    private RegistrationTypeService registrationTypeService;

    private OnlineRegService onlineRegService;

    private OnlineRegistration onlineReg;

    @BeforeEach
    void setUp() {
        // Built explicitly (not @InjectMocks): the constructor has two parameters of type
        // OnlineRegistrationRepository (onlineRegistrationRepository and repository) and two of
        // type ApplicationProperties (applicationProperties and properties), which Mockito's
        // name-based @InjectMocks disambiguation does not reliably resolve.
        onlineRegService = new OnlineRegService(applicationProperties, paymentTransactionRepository, onlineRegistrationRepository, congressRepository,
            registrationService, rtRepository, roomService, congressService, osRepository, onlineRegCustomQuestionRepository, oosRepository, rrtService,
            repository, orrtRepository, orosRepository, orcaRepository, accPeopleOnlineRepository, accPeopleRepository, rrRepository, rrrRepository,
            rrService, osService, pcsFileService, mailService, companyService, countryRepository, workplaceService, properties, discountCodeRepository,
            registrationTypeService);

        onlineReg = new OnlineRegistration();
        onlineReg.setId(1L);
        onlineReg.setDateOfApp(LocalDateTime.now());
        onlineReg.setCurrency("HUF");
    }

    @Test
    void getRegistrationTypeSubTotalAmountOfOnlineReg_withoutDirectTypeOrExtras_isZero() {
        when(orrtRepository.findAllByRegistration(onlineReg)).thenReturn(List.of());

        assertThat(onlineRegService.getRegistrationTypeSubTotalAmountOfOnlineReg(onlineReg)).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void getRegistrationTypeSubTotalAmountOfOnlineReg_withDirectTypeAndRegistrationDiscount_appliesDiscount() {
        RegistrationType registrationType = mock(RegistrationType.class);
        when(registrationType.getId()).thenReturn(10L);
        onlineReg.setRegistrationType(registrationType);
        onlineReg.setDiscountPercentage(10);
        onlineReg.setDiscountType(ChargeableItemType.REGISTRATION);

        when(rtRepository.findById(10L)).thenReturn(Optional.of(registrationType));
        when(rrtService.calculateRegFee(registrationType, onlineReg.getDateOfApp().toLocalDate())).thenReturn(new BigDecimal(HUNDRED));
        when(orrtRepository.findAllByRegistration(onlineReg)).thenReturn(List.of());

        BigDecimal result = onlineRegService.getRegistrationTypeSubTotalAmountOfOnlineReg(onlineReg);

        assertThat(result).isEqualByComparingTo(new BigDecimal("90"));
    }

    @Test
    void getRegistrationTypeSubTotalAmountOfOnlineReg_whenDiscountTypeIsDifferent_doesNotApplyDiscount() {
        RegistrationType registrationType = mock(RegistrationType.class);
        when(registrationType.getId()).thenReturn(10L);
        onlineReg.setRegistrationType(registrationType);
        onlineReg.setDiscountPercentage(10);
        onlineReg.setDiscountType(ChargeableItemType.HOTEL);

        when(rtRepository.findById(10L)).thenReturn(Optional.of(registrationType));
        when(rrtService.calculateRegFee(registrationType, onlineReg.getDateOfApp().toLocalDate())).thenReturn(new BigDecimal(HUNDRED));
        when(orrtRepository.findAllByRegistration(onlineReg)).thenReturn(List.of());

        BigDecimal result = onlineRegService.getRegistrationTypeSubTotalAmountOfOnlineReg(onlineReg);

        assertThat(result).isEqualByComparingTo(new BigDecimal(HUNDRED));
    }

    @Test
    void getRegistrationTypeSubTotalAmountOfOnlineReg_withExtraRegTypes_multipliesByAccompanyingPeopleCount() {
        when(orrtRepository.findAllByRegistration(onlineReg)).thenReturn(List.of());

        OnlineRegistrationRegistrationType orrt = mock(OnlineRegistrationRegistrationType.class);
        RegistrationType extraType = mock(RegistrationType.class);
        when(orrt.getRegistrationType()).thenReturn(extraType);
        when(orrtRepository.findAllByRegistration(onlineReg)).thenReturn(List.of(orrt));
        when(rrtService.calculateRegFee(extraType, onlineReg.getDateOfApp().toLocalDate())).thenReturn(new BigDecimal("50"));
        when(accPeopleOnlineRepository.findAllByOnlineRegistrationRegistrationType(orrt)).thenReturn(List.of(mock(AccPeopleOnline.class),
            mock(AccPeopleOnline.class)));

        BigDecimal result = onlineRegService.getRegistrationTypeSubTotalAmountOfOnlineReg(onlineReg);

        assertThat(result).isEqualByComparingTo(new BigDecimal(HUNDRED));
    }

    @Test
    void getHotelAmountOfOnlineReg_withoutRoom_isZero() {
        assertThat(onlineRegService.getHotelAmountOfOnlineReg(onlineReg)).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void getHotelAmountOfOnlineReg_withRoomAndHotelDiscount_appliesDiscountOverStayLength() {
        Room room = mock(Room.class);
        when(room.getId()).thenReturn(5L);
        when(room.getPrice()).thenReturn(new BigDecimal(FORTY));
        onlineReg.setRoom(room);
        onlineReg.setArrivalDate(LocalDate.of(2026, 6, 1));
        onlineReg.setDepartureDate(LocalDate.of(2026, 6, 3));
        onlineReg.setDiscountPercentage(50);
        onlineReg.setDiscountType(ChargeableItemType.HOTEL);
        when(roomService.getById(5L)).thenReturn(room);

        BigDecimal result = onlineRegService.getHotelAmountOfOnlineReg(onlineReg);

        assertThat(result).isEqualByComparingTo(new BigDecimal(FORTY));
    }

    @Test
    void getOptionalServiceTotalAmountOfOnlineReg_withoutServices_isZero() {
        when(orosRepository.findAllByRegistration(onlineReg)).thenReturn(List.of());

        assertThat(onlineRegService.getOptionalServiceTotalAmountOfOnlineReg(onlineReg)).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void getOptionalServiceTotalAmountOfOnlineReg_withServicesAndMatchingDiscount_appliesDiscount() {
        OptionalService optionalService = mock(OptionalService.class);
        when(optionalService.getPrice()).thenReturn(new BigDecimal("20"));
        OnlineRegistrationOptionalService oros = mock(OnlineRegistrationOptionalService.class);
        when(oros.getOptionalService()).thenReturn(optionalService);
        when(oros.getParticipant()).thenReturn(3);
        when(orosRepository.findAllByRegistration(onlineReg)).thenReturn(List.of(oros));
        onlineReg.setDiscountPercentage(25);
        onlineReg.setDiscountType(ChargeableItemType.OPTIONAL_SERVICE);

        BigDecimal result = onlineRegService.getOptionalServiceTotalAmountOfOnlineReg(onlineReg);

        assertThat(result).isEqualByComparingTo(new BigDecimal("45"));
    }

    @Test
    void getTotalAmountOfOnlineReg_sumsAllThreeSubTotals() {
        when(orrtRepository.findAllByRegistration(onlineReg)).thenReturn(List.of());
        when(orosRepository.findAllByRegistration(onlineReg)).thenReturn(List.of());

        assertThat(onlineRegService.getTotalAmountOfOnlineReg(onlineReg)).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void findConfigForOnline_whenUuidNotFound_throwsIllegalArgumentException() {
        when(congressRepository.findOneByUuid(MISSING_UUID)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> onlineRegService.findConfigForOnline(MISSING_UUID));
    }

    @Test
    void findConfigForOnline_whenFound_returnsConfig() {
        Congress congress = new Congress();
        congress.setId(2L);
        OnlineRegConfig config = new OnlineRegConfig();
        when(congressRepository.findOneByUuid(CONGRESS_UUID)).thenReturn(Optional.of(congress));
        when(congressService.getConfigByCongressId(2L)).thenReturn(config);

        assertThat(onlineRegService.findConfigForOnline(CONGRESS_UUID)).isEqualTo(config);
    }

    @Test
    void findCongressForOnline_whenUuidNotFound_returnsNull() {
        when(congressRepository.findOneByUuid(MISSING_UUID)).thenReturn(Optional.empty());

        assertThat(onlineRegService.findCongressForOnline(MISSING_UUID)).isNull();
    }

    @Test
    void findCongressForOnline_whenFound_marksDiscountAvailableBasedOnCodeCount() {
        Congress congress = new Congress();
        congress.setId(3L);
        congress.setName("Test Congress");
        OnlineRegConfig config = new OnlineRegConfig();
        when(congressRepository.findOneByUuid(CONGRESS_UUID)).thenReturn(Optional.of(congress));
        when(congressService.getConfigByCongressId(3L)).thenReturn(config);
        when(discountCodeRepository.countAllByCongressId(3L)).thenReturn(2L);

        CongressDTO result = onlineRegService.findCongressForOnline(CONGRESS_UUID);

        assertThat(result.getOnlineRegConfig().isDiscountAvailable()).isTrue();
    }

    @Test
    void getOnlineRegDiscountCode_whenNotFound_returnsEmpty() {
        when(discountCodeRepository.findOneByCongressUuidAndCode(CONGRESS_UUID, "X")).thenReturn(Optional.empty());

        assertThat(onlineRegService.getOnlineRegDiscountCode(CONGRESS_UUID, "X")).isEmpty();
    }

    @Test
    void getOnlineRegDiscountCode_whenFound_returnsDto() {
        OnlineRegDiscountCode code = mock(OnlineRegDiscountCode.class);
        when(code.getCode()).thenReturn("X");
        when(discountCodeRepository.findOneByCongressUuidAndCode(CONGRESS_UUID, "X")).thenReturn(Optional.of(code));

        Optional<OnlineRegDiscountCodeDTO> result = onlineRegService.getOnlineRegDiscountCode(CONGRESS_UUID, "X");

        assertThat(result).isPresent();
        assertThat(result.get().getCode()).isEqualTo("X");
    }

    @Test
    void save_storesEachExtraRegistrationTypeWithItsOwnTypeNotTheMainOne() {
        Congress congress = new Congress();
        congress.setId(5L);
        congress.setUuid(CONGRESS_UUID);
        when(congressRepository.findOneByUuid(CONGRESS_UUID)).thenReturn(Optional.of(congress));
        when(congressService.getConfigByCongressId(5L)).thenReturn(new OnlineRegConfig());
        RegistrationType mainType = new RegistrationType();
        mainType.setId(1L);
        RegistrationType accompanyingType = new RegistrationType();
        accompanyingType.setId(4L);
        when(registrationTypeService.findById(1L)).thenReturn(Optional.of(mainType));
        when(registrationTypeService.findById(4L)).thenReturn(Optional.of(accompanyingType));
        when(repository.save(any(OnlineRegistration.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(orrtRepository.save(any(OnlineRegistrationRegistrationType.class))).thenAnswer(invocation -> invocation.getArgument(0));

        OnlineAccPeopleVM accPeople = new OnlineAccPeopleVM();
        accPeople.setLastName(ACC_LAST_NAME);
        accPeople.setFirstName("Peter");
        OnlineRegRegTypeVM extra = new OnlineRegRegTypeVM();
        extra.setRegistrationTypeId(4L);
        extra.setAccompanies(List.of(accPeople));
        OnlineRegistrationVM vm = new OnlineRegistrationVM();
        vm.setUuid(CONGRESS_UUID);
        vm.setCurrency("huf");
        vm.setRegistrationTypeId(1L);
        vm.setExtraRegTypes(List.of(extra));
        vm.setOptionalServices(List.of());
        vm.setCustomAnswers(List.of());

        onlineRegService.save(vm);

        ArgumentCaptor<OnlineRegistrationRegistrationType> extraCaptor = ArgumentCaptor.forClass(OnlineRegistrationRegistrationType.class);
        verify(orrtRepository).save(extraCaptor.capture());
        assertThat(extraCaptor.getValue().getRegistrationType()).isSameAs(accompanyingType);
        ArgumentCaptor<AccPeopleOnline> accCaptor = ArgumentCaptor.forClass(AccPeopleOnline.class);
        verify(accPeopleOnlineRepository).save(accCaptor.capture());
        assertThat(accCaptor.getValue().getOnlineRegistrationRegistrationType()).isSameAs(extraCaptor.getValue());
        assertThat(accCaptor.getValue().getLastName()).isEqualTo(ACC_LAST_NAME);
    }

    @Test
    void delete_cascadesExtraRegTypesAndOptionalServicesThenRemovesTheOnlineRegistration() {
        when(repository.findEagerById(1L)).thenReturn(Optional.of(onlineReg));
        OnlineRegistrationRegistrationType orrt = mock(OnlineRegistrationRegistrationType.class);
        when(orrtRepository.findAllByRegistration(onlineReg)).thenReturn(List.of(orrt));
        when(accPeopleOnlineRepository.findAllByOnlineRegistrationRegistrationType(orrt)).thenReturn(List.of());
        when(orosRepository.findAllByRegistration(onlineReg)).thenReturn(List.of());

        onlineRegService.delete(1L);

        verify(orrtRepository).deleteAll(List.of(orrt));
        verify(pcsFileService).deleteAllByOnlineRegistrationId(1L);
        verify(repository).delete(onlineReg);
    }

    @Test
    void acceptAll_callsAcceptForEverySelectedId() {
        OnlineRegService spyService = spy(onlineRegService);
        OnlineRegistration or1 = new OnlineRegistration();
        or1.setId(1L);
        OnlineRegistration or2 = new OnlineRegistration();
        or2.setId(2L);
        doReturn(or1).when(spyService).getById(1L);
        doReturn(or2).when(spyService).getById(2L);
        OnlineRegistrationVM vm1 = new OnlineRegistrationVM();
        vm1.setId(1L);
        doReturn(vm1).when(spyService).createVM(or1);
        OnlineRegistrationVM vm2 = new OnlineRegistrationVM();
        vm2.setId(2L);
        doReturn(vm2).when(spyService).createVM(or2);
        doReturn(new Registration()).when(spyService).accept(any());

        OnlineRegFilterVM filter = new OnlineRegFilterVM();
        filter.setOnlineRegIdList(List.of(1L, 2L));

        spyService.acceptAll(filter);

        verify(spyService).accept(eq(vm1));
        verify(spyService).accept(eq(vm2));
    }

    @Test
    void deleteAll_callsDeleteForEverySelectedId() {
        OnlineRegService spyService = spy(onlineRegService);
        doNothing().when(spyService).delete(any());

        OnlineRegFilterVM filter = new OnlineRegFilterVM();
        filter.setOnlineRegIdList(List.of(1L, 2L, 3L));

        spyService.deleteAll(filter);

        verify(spyService).delete(1L);
        verify(spyService).delete(2L);
        verify(spyService).delete(3L);
    }
}
