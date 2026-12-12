package hu.congressline.pcs.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

import hu.congressline.pcs.domain.CongressHotel;

public interface CongressHotelRepository extends JpaRepository<CongressHotel, Long> {

    List<CongressHotel> findByCongressId(Long id);

    // the join alias matches the property name, so sorting by hotel.code / hotel.name / hotel.city uses this join
    @Query("select ch from CongressHotel ch join ch.hotel hotel where ch.congress.id = :congressId and ("
        + "lower(hotel.code) like lower(concat(:keyword, '%')) "
        + "or lower(hotel.name) like lower(concat(:keyword, '%')) "
        + "or lower(coalesce(hotel.city, '')) like lower(concat(:keyword, '%')))")
    Page<CongressHotel> searchByCongressId(@Param("congressId") Long congressId, @Param("keyword") String keyword, Pageable pageable);

    void deleteAllByCongressId(Long id);
}
