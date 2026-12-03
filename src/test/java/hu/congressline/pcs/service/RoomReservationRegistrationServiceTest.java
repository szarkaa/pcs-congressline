package hu.congressline.pcs.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import hu.congressline.pcs.domain.ChargeableItemInvoiceHistory;
import hu.congressline.pcs.domain.GroupDiscountInvoiceHistory;
import hu.congressline.pcs.domain.Invoice;
import hu.congressline.pcs.domain.RoomReservation;
import hu.congressline.pcs.domain.RoomReservationRegistration;
import hu.congressline.pcs.repository.ChargeableItemInvoiceHistoryRepository;
import hu.congressline.pcs.repository.GroupDiscountInvoiceHistoryRepository;
import hu.congressline.pcs.repository.RoomReservationRegistrationRepository;
import hu.congressline.pcs.repository.RoomReservationRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RoomReservationRegistrationServiceTest {

    private static final Long RRR_ID = 25L;
    private static final Long RR_ID = 40L;

    @Mock
    private RoomReservationRegistrationRepository repository;
    @Mock
    private RoomReservationRepository rrRepository;
    @Mock
    private ChargeableItemInvoiceHistoryRepository ciihRepository;
    @Mock
    private GroupDiscountInvoiceHistoryRepository gdihRepository;

    private RoomReservationRegistrationService service;

    @BeforeEach
    void setUp() {
        service = new RoomReservationRegistrationService(repository, rrRepository, ciihRepository, gdihRepository);
    }

    private RoomReservationRegistration rrrWithOccupancy(int occupancy) {
        RoomReservation rr = new RoomReservation();
        rr.setId(RR_ID);
        List<RoomReservationRegistration> occupants = new ArrayList<>();
        for (int i = 0; i < occupancy; i++) {
            occupants.add(new RoomReservationRegistration());
        }
        rr.setRoomReservationRegistrations(occupants);

        RoomReservationRegistration rrr = new RoomReservationRegistration();
        rrr.setId(RRR_ID);
        rrr.setRoomReservation(rr);
        return rrr;
    }

    @Test
    void getById_whenNotFound_throwsIllegalArgumentException() {
        when(repository.findById(404L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> service.getById(404L));
    }

    @Test
    void delete_whenSingleOccupancy_deletesTheRoomReservation() {
        when(repository.findById(RRR_ID)).thenReturn(Optional.of(rrrWithOccupancy(1)));
        when(ciihRepository.findAllByChargeableItemIdOrderByIdDesc(RRR_ID)).thenReturn(List.of());
        when(gdihRepository.findAllByChargeableItemIdOrderByIdDesc(RRR_ID)).thenReturn(List.of());

        service.delete(RRR_ID);

        verify(rrRepository).deleteById(RR_ID);
        verify(repository, never()).deleteById(RRR_ID);
    }

    @Test
    void delete_whenSharedOccupancy_deletesOnlyThisRegistration() {
        when(repository.findById(RRR_ID)).thenReturn(Optional.of(rrrWithOccupancy(2)));
        when(ciihRepository.findAllByChargeableItemIdOrderByIdDesc(RRR_ID)).thenReturn(List.of());
        when(gdihRepository.findAllByChargeableItemIdOrderByIdDesc(RRR_ID)).thenReturn(List.of());

        service.delete(RRR_ID);

        verify(repository).deleteById(RRR_ID);
        verify(rrRepository, never()).deleteById(any());
    }

    @Test
    void delete_whenLastInvoiceIsStorno_deletesInvoiceHistory() {
        when(repository.findById(RRR_ID)).thenReturn(Optional.of(rrrWithOccupancy(1)));
        Invoice stornoInvoice = new Invoice();
        stornoInvoice.setStorno(true);
        ChargeableItemInvoiceHistory history = new ChargeableItemInvoiceHistory();
        history.setInvoice(stornoInvoice);
        when(ciihRepository.findAllByChargeableItemIdOrderByIdDesc(RRR_ID)).thenReturn(List.of(history));
        when(gdihRepository.findAllByChargeableItemIdOrderByIdDesc(RRR_ID)).thenReturn(List.of());

        service.delete(RRR_ID);

        verify(ciihRepository).deleteAll(List.of(history));
    }

    @Test
    void delete_whenLastGroupInvoiceIsStorno_deletesGroupInvoiceHistory() {
        when(repository.findById(RRR_ID)).thenReturn(Optional.of(rrrWithOccupancy(1)));
        when(ciihRepository.findAllByChargeableItemIdOrderByIdDesc(RRR_ID)).thenReturn(List.of());
        Invoice stornoInvoice = new Invoice();
        stornoInvoice.setStorno(true);
        GroupDiscountInvoiceHistory groupHistory = new GroupDiscountInvoiceHistory();
        groupHistory.setInvoice(stornoInvoice);
        when(gdihRepository.findAllByChargeableItemIdOrderByIdDesc(RRR_ID)).thenReturn(List.of(groupHistory));

        service.delete(RRR_ID);

        verify(gdihRepository).deleteAll(List.of(groupHistory));
    }

    @Test
    void findAllByRegistrationId_delegatesToRepository() {
        List<RoomReservationRegistration> expected = List.of(new RoomReservationRegistration());
        when(repository.findAllByRegistrationId(5L)).thenReturn(expected);

        assertThat(service.findAllByRegistrationId(5L)).isEqualTo(expected);
    }
}
