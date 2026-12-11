package hu.congressline.pcs.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

import hu.congressline.pcs.domain.Hotel;

public interface HotelRepository extends JpaRepository<Hotel, Long> {

    Optional<Hotel> findOneByCode(String code);

    @Query("select h from Hotel h left join h.country c where "
        + "lower(h.code) like lower(concat(:keyword, '%')) "
        + "or lower(h.name) like lower(concat(:keyword, '%')) "
        + "or lower(coalesce(h.state, '')) like lower(concat(:keyword, '%')) "
        + "or lower(h.zipCode) like lower(concat(:keyword, '%')) "
        + "or lower(h.city) like lower(concat(:keyword, '%')) "
        + "or lower(h.street) like lower(concat(:keyword, '%')) "
        + "or lower(coalesce(h.phone, '')) like lower(concat(:keyword, '%')) "
        + "or lower(coalesce(h.email, '')) like lower(concat(:keyword, '%')) "
        + "or lower(coalesce(h.contactName, '')) like lower(concat(:keyword, '%')) "
        + "or lower(coalesce(c.name, '')) like lower(concat(:keyword, '%'))")
    Page<Hotel> search(@Param("keyword") String keyword, Pageable pageable);
}
