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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import hu.congressline.pcs.domain.Congress;
import hu.congressline.pcs.domain.CongressHotel;
import hu.congressline.pcs.domain.Currency;
import hu.congressline.pcs.domain.Hotel;
import hu.congressline.pcs.domain.OnlineRegistration;
import hu.congressline.pcs.domain.PayingGroup;
import hu.congressline.pcs.domain.PayingGroupItem;
import hu.congressline.pcs.domain.Registration;
import hu.congressline.pcs.domain.Room;
import hu.congressline.pcs.domain.RoomReservation;
import hu.congressline.pcs.domain.RoomReservationRegistration;
import hu.congressline.pcs.domain.VatInfo;
import hu.congressline.pcs.repository.OnlineRegistrationRepository;
import hu.congressline.pcs.repository.RegistrationRepository;
import hu.congressline.pcs.repository.RoomReservationRegistrationRepository;
import hu.congressline.pcs.repository.RoomReservationRepository;
import hu.congressline.pcs.service.dto.RoomReservationDTO;
import hu.congressline.pcs.web.rest.vm.RoomReservationVM;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RoomReservationServiceTest {

    private static final Long ROOM_ID = 4L;
    private static final Long REGISTRATION_ID = 5L;
    private static final String COMMENT = "Late arrival";

    @Mock
    private RegistrationRepository registrationRepository;
    @Mock
    private RoomReservationRepository rrRepository;
    @Mock
    private RoomReservationRegistrationRepository rrrRepository;
    @Mock
    private OnlineRegistrationRepository onlineRegistrationRepository;
    @Mock
    private DiscountService discountService;
    @Mock
    private RoomService roomService;
    @Mock
    private PayingGroupItemService payingGroupItemService;

    private RoomReservationService roomReservationService;

    @BeforeEach
    void setUp() {
        roomReservationService = new RoomReservationService(registrationRepository, rrRepository, rrrRepository, onlineRegistrationRepository,
            discountService, roomService, payingGroupItemService);
    }

    private Room roomWithPrice(BigDecimal price) {
        Room room = new Room();
        room.setId(ROOM_ID);
        room.setRoomType("Double");
        room.setPrice(price);
        Currency currency = new Currency();
        currency.setCurrency("HUF");
        room.setCurrency(currency);
        VatInfo vatInfo = new VatInfo();
        vatInfo.setVat(27);
        vatInfo.setSzj("SZJ-1");
        room.setVatInfo(vatInfo);
        CongressHotel congressHotel = new CongressHotel();
        Hotel hotel = new Hotel();
        hotel.setName("Grand Hotel");
        congressHotel.setHotel(hotel);
        room.setCongressHotel(congressHotel);
        return room;
    }

    @Test
    void save_fromViewModel_createsRoomReservationAndRegistersIt() {
        RoomReservationVM viewModel = new RoomReservationVM();
        viewModel.setRoomId(ROOM_ID);
        viewModel.setArrivalDate(LocalDate.of(2026, 5, 1));
        viewModel.setDepartureDate(LocalDate.of(2026, 5, 3));
        viewModel.setShared(false);
        viewModel.setRegistrationId(REGISTRATION_ID);
        viewModel.setComment(COMMENT);

        Room room = roomWithPrice(BigDecimal.TEN);
        when(roomService.getById(ROOM_ID)).thenReturn(room);
        when(rrRepository.save(any(RoomReservation.class))).thenAnswer(invocation -> invocation.getArgument(0));
        Registration registration = new Registration();
        registration.setId(REGISTRATION_ID);
        when(registrationRepository.findById(REGISTRATION_ID)).thenReturn(Optional.of(registration));
        when(rrrRepository.save(any(RoomReservationRegistration.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RoomReservationRegistration result = roomReservationService.save(viewModel);

        assertThat(result.getRegistration()).isEqualTo(registration);
        assertThat(result.getRoomReservation().getRoom()).isEqualTo(room);
        assertThat(result.getComment()).isEqualTo(COMMENT);
        assertThat(result.getRoomReservation().getRoomReservationRegistrations()).containsExactly(result);
    }

    @Test
    void save_fromViewModel_whenRegistrationNotFound_throws() {
        RoomReservationVM viewModel = new RoomReservationVM();
        viewModel.setRoomId(ROOM_ID);
        viewModel.setArrivalDate(LocalDate.of(2026, 5, 1));
        viewModel.setDepartureDate(LocalDate.of(2026, 5, 3));
        viewModel.setRegistrationId(REGISTRATION_ID);

        when(roomService.getById(ROOM_ID)).thenReturn(roomWithPrice(BigDecimal.TEN));
        when(rrRepository.save(any(RoomReservation.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(registrationRepository.findById(REGISTRATION_ID)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> roomReservationService.save(viewModel));
    }

    @Test
    void update_resolvesRoomAndUpdatesReservationFields() {
        RoomReservationRegistration rrr = new RoomReservationRegistration();
        rrr.setId(20L);
        RoomReservation rr = new RoomReservation();
        rr.setArrivalDate(LocalDate.of(2026, 1, 1));
        rr.setDepartureDate(LocalDate.of(2026, 1, 2));
        rrr.setRoomReservation(rr);
        when(rrrRepository.findById(20L)).thenReturn(Optional.of(rrr));
        when(rrrRepository.save(any(RoomReservationRegistration.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Room newRoom = roomWithPrice(BigDecimal.TEN);
        when(roomService.getById(ROOM_ID)).thenReturn(newRoom);

        RoomReservationVM viewModel = new RoomReservationVM();
        viewModel.setId(20L);
        viewModel.setRoomId(ROOM_ID);
        viewModel.setArrivalDate(LocalDate.of(2026, 5, 1));
        viewModel.setDepartureDate(LocalDate.of(2026, 5, 3));

        RoomReservationRegistration result = roomReservationService.update(viewModel);

        assertThat(result.getRoomReservation().getRoom()).isEqualTo(newRoom);
        assertThat(result.getRoomReservation().getArrivalDate()).isEqualTo(LocalDate.of(2026, 5, 1));
    }

    @Test
    void getAvailableReservedDates_unionsReservationAndOnlineRegistrationDates() {
        RoomReservation rr = new RoomReservation();
        rr.setArrivalDate(LocalDate.of(2026, 1, 1));
        rr.setDepartureDate(LocalDate.of(2026, 1, 3));
        when(rrRepository.findAllByRoomId(ROOM_ID)).thenReturn(List.of(rr));

        OnlineRegistration onlineRegistration = new OnlineRegistration();
        onlineRegistration.setArrivalDate(LocalDate.of(2026, 1, 3));
        onlineRegistration.setDepartureDate(LocalDate.of(2026, 1, 4));
        when(onlineRegistrationRepository.findAllByRoomId(ROOM_ID)).thenReturn(List.of(onlineRegistration));

        List<LocalDate> result = roomReservationService.getAvailableReservedDates(ROOM_ID);

        assertThat(result).containsExactly(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 2), LocalDate.of(2026, 1, 3));
    }

    @Test
    void getReservationCountByRoomId_sumsBothRepositories() {
        LocalDate date = LocalDate.of(2026, 1, 1);
        when(rrRepository.countReservationsByRoomAndDate(ROOM_ID, date)).thenReturn(2L);
        when(onlineRegistrationRepository.countReservationsByRoomAndDate(ROOM_ID, date)).thenReturn(3L);

        assertThat(roomReservationService.getReservationCountByRoomId(ROOM_ID, date)).isEqualTo(5L);
    }

    @Test
    void getAllReservationCountByRoomId_buildsMapForEveryAvailableDate() {
        RoomReservation rr = new RoomReservation();
        rr.setArrivalDate(LocalDate.of(2026, 1, 1));
        rr.setDepartureDate(LocalDate.of(2026, 1, 2));
        when(rrRepository.findAllByRoomId(ROOM_ID)).thenReturn(List.of(rr));
        when(onlineRegistrationRepository.findAllByRoomId(ROOM_ID)).thenReturn(List.of());
        when(rrRepository.countReservationsByRoomAndDate(ROOM_ID, LocalDate.of(2026, 1, 1))).thenReturn(1L);
        when(onlineRegistrationRepository.countReservationsByRoomAndDate(ROOM_ID, LocalDate.of(2026, 1, 1))).thenReturn(0L);

        Map<LocalDate, Long> result = roomReservationService.getAllReservationCountByRoomId(ROOM_ID);

        assertThat(result).containsEntry(LocalDate.of(2026, 1, 1), 1L);
    }

    @Test
    void findAllByRegistrationId_withoutPayingGroupItem_usesChargeableItemPriceDirectly() {
        RoomReservationRegistration rrr = buildRoomReservationRegistration(null);
        when(rrrRepository.findAllByRegistrationId(REGISTRATION_ID)).thenReturn(List.of(rrr));

        List<RoomReservationDTO> result = roomReservationService.findAllByRegistrationId(REGISTRATION_ID);

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().getPriceWithDiscount()).isEqualTo(result.getFirst().getChargeableItemPrice());
        verify(discountService, never()).getRoomReservationPriceWithDiscount(any(), any());
    }

    @Test
    void findAllByRegistrationId_withPayingGroupItem_appliesDiscountFromDiscountService() {
        PayingGroupItem payingGroupItem = new PayingGroupItem();
        payingGroupItem.setName("Sponsor item");
        PayingGroup payingGroup = new PayingGroup();
        payingGroup.setName("Sponsor Kft.");
        payingGroupItem.setPayingGroup(payingGroup);
        RoomReservationRegistration rrr = buildRoomReservationRegistration(payingGroupItem);
        when(rrrRepository.findAllByRegistrationId(REGISTRATION_ID)).thenReturn(List.of(rrr));
        when(discountService.getRoomReservationPriceWithDiscount(payingGroupItem, rrr)).thenReturn(new BigDecimal("8"));

        List<RoomReservationDTO> result = roomReservationService.findAllByRegistrationId(REGISTRATION_ID);

        assertThat(result.getFirst().getPriceWithDiscount()).isEqualTo(new BigDecimal("8"));
    }

    private RoomReservationRegistration buildRoomReservationRegistration(PayingGroupItem payingGroupItem) {
        Room room = roomWithPrice(BigDecimal.TEN);
        RoomReservation rr = new RoomReservation();
        rr.setArrivalDate(LocalDate.of(2026, 1, 1));
        rr.setDepartureDate(LocalDate.of(2026, 1, 3));
        rr.setRoom(room);
        rr.setRoomReservationRegistrations(new ArrayList<>());

        Registration registration = new Registration();
        registration.setId(REGISTRATION_ID);
        registration.setFirstName("John");
        registration.setLastName("Doe");

        RoomReservationRegistration rrr = new RoomReservationRegistration();
        rrr.setId(30L);
        rrr.setRoomReservation(rr);
        rrr.setRegistration(registration);
        rrr.setPayingGroupItem(payingGroupItem);
        rr.getRoomReservationRegistrations().add(rrr);
        return rrr;
    }

    @Test
    void deleteAllByRegistrationId_whenSingleOccupancy_deletesRoomReservation() {
        RoomReservation rr = new RoomReservation();
        rr.setId(40L);
        rr.setRoomReservationRegistrations(List.of(new RoomReservationRegistration()));
        when(rrRepository.findAllByRegistrationId(REGISTRATION_ID)).thenReturn(List.of(rr));

        roomReservationService.deleteAllByRegistrationId(REGISTRATION_ID);

        verify(rrRepository).deleteById(40L);
        verify(rrrRepository).deleteAllByRegistrationId(REGISTRATION_ID);
    }

    @Test
    void deleteAllByRegistrationId_whenSharedOccupancy_keepsRoomReservation() {
        RoomReservation rr = new RoomReservation();
        rr.setId(40L);
        rr.setRoomReservationRegistrations(List.of(new RoomReservationRegistration(), new RoomReservationRegistration()));
        when(rrRepository.findAllByRegistrationId(REGISTRATION_ID)).thenReturn(List.of(rr));

        roomReservationService.deleteAllByRegistrationId(REGISTRATION_ID);

        verify(rrRepository, never()).deleteById(40L);
        verify(rrrRepository).deleteAllByRegistrationId(REGISTRATION_ID);
    }

    @Test
    void findAllRoomReservationByHotelAndCongress_delegatesToRepository() {
        Congress congress = new Congress();
        Hotel hotel = new Hotel();
        List<RoomReservation> expected = List.of(new RoomReservation());
        when(rrRepository.findAllByCongressAndHotel(congress, hotel)).thenReturn(expected);

        assertThat(roomReservationService.findAllRoomReservationByHotelAndCongress(congress, hotel)).isEqualTo(expected);
    }
}
