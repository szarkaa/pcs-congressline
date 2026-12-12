package hu.congressline.pcs.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

import hu.congressline.pcs.domain.Room;
import hu.congressline.pcs.domain.enumeration.OnlineVisibility;

public interface RoomRepository extends JpaRepository<Room, Long> {

    List<Room> findAllByCongressHotelId(Long id);

    // the join aliases match the property names, so sorting by currency.currency / vatInfo.name uses these left joins
    @Query("select r from Room r left join r.currency currency left join r.vatInfo vatInfo where r.congressHotel.id = :congressHotelId and ("
        + "lower(r.roomType) like lower(concat(:keyword, '%')) "
        + "or lower(coalesce(currency.currency, '')) like lower(concat(:keyword, '%')) "
        + "or lower(coalesce(vatInfo.name, '')) like lower(concat(:keyword, '%')))")
    Page<Room> searchByCongressHotelId(@Param("congressHotelId") Long congressHotelId, @Param("keyword") String keyword, Pageable pageable);

    List<Room> findAllByCongressHotelCongressId(Long id);

    void deleteAllByCongressHotelCongressId(Long id);

    List<Room> findByOnlineVisibilityAndCongressHotelCongressUuidAndCurrencyCurrency(OnlineVisibility visibility, String uuid, String currency);

    Optional<Room> findOneByRoomTypeAndCongressHotelId(String roomType, Long congressId);

    Optional<Room> findOneByRoomTypeAndCongressHotelIdAndIdNot(String roomType, Long congressId, Long id);
}
