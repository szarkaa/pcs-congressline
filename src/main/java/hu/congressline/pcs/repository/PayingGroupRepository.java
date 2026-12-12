package hu.congressline.pcs.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

import hu.congressline.pcs.domain.PayingGroup;

public interface PayingGroupRepository extends JpaRepository<PayingGroup, Long> {

    List<PayingGroup> findByCongressIdOrderByName(Long id);

    // the join aliases match the property names, so sorting by country.name / currency.currency uses these left joins
    @Query("select p from PayingGroup p left join p.country country left join p.currency currency where p.congress.id = :congressId and ("
        + "lower(p.name) like lower(concat(:keyword, '%')) "
        + "or lower(coalesce(p.taxNumber, '')) like lower(concat(:keyword, '%')) "
        + "or lower(coalesce(p.city, '')) like lower(concat(:keyword, '%')) "
        + "or lower(coalesce(p.contactName, '')) like lower(concat(:keyword, '%')) "
        + "or lower(coalesce(p.email, '')) like lower(concat(:keyword, '%')) "
        + "or lower(coalesce(country.name, '')) like lower(concat(:keyword, '%')) "
        + "or lower(coalesce(currency.currency, '')) like lower(concat(:keyword, '%')))")
    Page<PayingGroup> searchByCongressId(@Param("congressId") Long congressId, @Param("keyword") String keyword, Pageable pageable);
}
