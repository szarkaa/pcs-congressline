package hu.congressline.pcs.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import hu.congressline.pcs.domain.Congress;
import hu.congressline.pcs.domain.CongressHotel;
import hu.congressline.pcs.domain.Currency;
import hu.congressline.pcs.domain.Hotel;
import hu.congressline.pcs.domain.Room;
import hu.congressline.pcs.repository.CongressHotelRepository;
import hu.congressline.pcs.repository.CongressRepository;
import hu.congressline.pcs.repository.HotelRepository;
import hu.congressline.pcs.repository.RoomRepository;
import hu.congressline.pcs.web.rest.vm.CongressHotelVM;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CongressHotelServiceTest {

    private static final Long CONGRESS_ID = 1L;
    private static final Long HOTEL_ID = 2L;

    @Mock
    private CongressHotelRepository repository;
    @Mock
    private HotelRepository hotelRepository;
    @Mock
    private RoomRepository roomRepository;
    @Mock
    private CongressRepository congressRepository;

    private CongressHotelService congressHotelService;

    @BeforeEach
    void setUp() {
        congressHotelService = new CongressHotelService(repository, hotelRepository, roomRepository, congressRepository);
    }

    @Test
    void save_fromViewModel_whenNew_resolvesHotelAndCongress() {
        CongressHotelVM viewModel = new CongressHotelVM();
        viewModel.setHotelId(HOTEL_ID);
        viewModel.setCongressId(CONGRESS_ID);

        Hotel hotel = new Hotel();
        hotel.setId(HOTEL_ID);
        Congress congress = new Congress();
        congress.setId(CONGRESS_ID);
        when(hotelRepository.findById(HOTEL_ID)).thenReturn(Optional.of(hotel));
        when(congressRepository.findById(CONGRESS_ID)).thenReturn(Optional.of(congress));
        when(repository.save(any(CongressHotel.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CongressHotel result = congressHotelService.save(viewModel);

        assertThat(result.getHotel()).isEqualTo(hotel);
        assertThat(result.getCongress()).isEqualTo(congress);
    }

    @Test
    void save_fromViewModel_whenCongressNotFound_throws() {
        CongressHotelVM viewModel = new CongressHotelVM();
        viewModel.setHotelId(HOTEL_ID);
        viewModel.setCongressId(CONGRESS_ID);
        when(hotelRepository.findById(HOTEL_ID)).thenReturn(Optional.of(new Hotel()));
        when(congressRepository.findById(CONGRESS_ID)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> congressHotelService.save(viewModel));
    }

    @Test
    void save_fromViewModel_whenUpdatingExisting_doesNotLookUpCongressAgain() {
        Congress congress = new Congress();
        congress.setId(CONGRESS_ID);
        CongressHotel existing = new CongressHotel();
        existing.setId(10L);
        existing.setCongress(congress);
        when(repository.findById(10L)).thenReturn(Optional.of(existing));
        when(repository.save(any(CongressHotel.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CongressHotelVM viewModel = new CongressHotelVM();
        viewModel.setId(10L);
        viewModel.setHotelId(HOTEL_ID);
        viewModel.setCongressId(CONGRESS_ID);

        congressHotelService.save(viewModel);

        verify(congressRepository, never()).findById(any());
    }

    @Test
    void getById_whenNotFound_throwsIllegalArgumentException() {
        when(repository.findById(404L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> congressHotelService.getById(404L));
    }

    @Test
    void deleteByCongressId_deletesRoomsThenCongressHotels() {
        congressHotelService.deleteByCongressId(CONGRESS_ID);

        verify(roomRepository).deleteAllByCongressHotelCongressId(CONGRESS_ID);
        verify(repository).deleteAllByCongressId(CONGRESS_ID);
    }

    @Test
    void migrate_whenToCongressNotFound_throws() {
        when(congressRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> congressHotelService.migrate(1L, 99L, true));
    }

    @Test
    void migrate_copiesHotelsAndRoomsWithMatchingCurrency() {
        Currency huf = new Currency();
        huf.setId(1L);
        Currency usd = new Currency();
        usd.setId(2L);

        Congress toCongress = new Congress();
        toCongress.setId(99L);
        toCongress.setCurrencies(new HashSet<>(Set.of(huf)));
        when(congressRepository.findById(99L)).thenReturn(Optional.of(toCongress));

        CongressHotel sourceCongressHotel = new CongressHotel();
        sourceCongressHotel.setId(1L);
        Hotel hotel = new Hotel();
        sourceCongressHotel.setHotel(hotel);
        when(repository.findByCongressId(1L)).thenReturn(List.of(sourceCongressHotel));

        CongressHotel savedCopy = new CongressHotel();
        savedCopy.setId(55L);
        when(repository.save(any(CongressHotel.class))).thenReturn(savedCopy);

        Room matchingRoom = new Room();
        matchingRoom.setId(1L);
        matchingRoom.setCurrency(huf);
        Room nonMatchingRoom = new Room();
        nonMatchingRoom.setId(2L);
        nonMatchingRoom.setCurrency(usd);
        when(roomRepository.findAllByCongressHotelId(sourceCongressHotel.getId())).thenReturn(List.of(matchingRoom, nonMatchingRoom));

        congressHotelService.migrate(1L, 99L, true);

        verify(repository).save(any(CongressHotel.class));
        verify(roomRepository, times(1)).save(any(Room.class));
    }

    @Test
    void migrate_whenMigrateRoomFalse_doesNotCopyRooms() {
        Congress toCongress = new Congress();
        toCongress.setId(99L);
        when(congressRepository.findById(99L)).thenReturn(Optional.of(toCongress));

        CongressHotel sourceCongressHotel = new CongressHotel();
        sourceCongressHotel.setId(1L);
        sourceCongressHotel.setHotel(new Hotel());
        when(repository.findByCongressId(1L)).thenReturn(List.of(sourceCongressHotel));
        when(repository.save(any(CongressHotel.class))).thenReturn(new CongressHotel());

        congressHotelService.migrate(1L, 99L, false);

        verify(repository).save(any(CongressHotel.class));
        verify(roomRepository, never()).findAllByCongressHotelId(any());
        verify(roomRepository, never()).save(any(Room.class));
    }
}
