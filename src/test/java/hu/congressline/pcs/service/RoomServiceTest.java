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

import hu.congressline.pcs.domain.CongressHotel;
import hu.congressline.pcs.domain.Currency;
import hu.congressline.pcs.domain.Room;
import hu.congressline.pcs.domain.VatInfo;
import hu.congressline.pcs.domain.enumeration.OnlineVisibility;
import hu.congressline.pcs.repository.CurrencyRepository;
import hu.congressline.pcs.repository.RoomRepository;
import hu.congressline.pcs.repository.VatInfoRepository;
import hu.congressline.pcs.web.rest.vm.RoomVM;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RoomServiceTest {

    private static final Long CONGRESS_HOTEL_ID = 7L;
    private static final String CONGRESS_UUID = "uuid-1";
    private static final String CURRENCY_CODE = "HUF";
    private static final String ROOM_TYPE_DOUBLE = "Double";

    @Mock
    private RoomRepository repository;
    @Mock
    private VatInfoRepository vatInfoRepository;
    @Mock
    private CurrencyRepository currencyRepository;
    @Mock
    private CongressHotelService congressHotelService;

    private RoomService roomService;

    @BeforeEach
    void setUp() {
        roomService = new RoomService(repository, vatInfoRepository, currencyRepository, congressHotelService);
    }

    private RoomVM baseViewModel() {
        RoomVM viewModel = new RoomVM();
        viewModel.setRoomType(ROOM_TYPE_DOUBLE);
        viewModel.setBed(2);
        viewModel.setQuantity(10);
        viewModel.setVatInfoId(1L);
        viewModel.setCurrencyId(2L);
        viewModel.setCongressHotelId(CONGRESS_HOTEL_ID);
        return viewModel;
    }

    @Test
    void save_fromViewModel_whenNew_resolvesVatInfoCurrencyAndCongressHotel() {
        VatInfo vatInfo = new VatInfo();
        vatInfo.setId(1L);
        Currency currency = new Currency();
        currency.setId(2L);
        CongressHotel congressHotel = new CongressHotel();
        congressHotel.setId(CONGRESS_HOTEL_ID);

        when(vatInfoRepository.findById(1L)).thenReturn(Optional.of(vatInfo));
        when(currencyRepository.findById(2L)).thenReturn(Optional.of(currency));
        when(congressHotelService.getById(CONGRESS_HOTEL_ID)).thenReturn(congressHotel);
        when(repository.save(any(Room.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Room result = roomService.save(baseViewModel());

        assertThat(result.getVatInfo()).isEqualTo(vatInfo);
        assertThat(result.getCurrency()).isEqualTo(currency);
        assertThat(result.getCongressHotel()).isEqualTo(congressHotel);
        assertThat(result.getRoomType()).isEqualTo(ROOM_TYPE_DOUBLE);
    }

    @Test
    void save_fromViewModel_whenUpdatingExisting_doesNotLookUpCongressHotelAgain() {
        CongressHotel congressHotel = new CongressHotel();
        congressHotel.setId(CONGRESS_HOTEL_ID);
        Room existing = new Room();
        existing.setId(20L);
        existing.setCongressHotel(congressHotel);
        when(repository.findById(20L)).thenReturn(Optional.of(existing));
        when(repository.save(any(Room.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RoomVM viewModel = baseViewModel();
        viewModel.setId(20L);

        roomService.save(viewModel);

        verify(congressHotelService, never()).getById(any());
    }

    @Test
    void getById_whenNotFound_throwsIllegalArgumentException() {
        when(repository.findById(404L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> roomService.getById(404L));
    }

    @Test
    void findAllOnlineRooms_upperCasesCurrencyAndDelegatesToRepository() {
        List<Room> expected = List.of(new Room());
        when(repository.findByOnlineVisibilityAndCongressHotelCongressUuidAndCurrencyCurrency(OnlineVisibility.VISIBLE, CONGRESS_UUID, CURRENCY_CODE))
            .thenReturn(expected);

        List<Room> result = roomService.findAllOnlineRooms(CONGRESS_UUID, "huf");

        assertThat(result).isEqualTo(expected);
    }

    @Test
    void findAllByCongressHotelId_delegatesToRepository() {
        List<Room> expected = List.of(new Room());
        when(repository.findAllByCongressHotelId(CONGRESS_HOTEL_ID)).thenReturn(expected);

        assertThat(roomService.findAllByCongressHotelId(CONGRESS_HOTEL_ID)).isEqualTo(expected);
    }

    @Test
    void delete_delegatesToRepository() {
        roomService.delete(5L);

        verify(repository).deleteById(5L);
    }
}
