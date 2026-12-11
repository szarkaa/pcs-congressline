package hu.congressline.pcs.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

import hu.congressline.pcs.domain.MiscService;

public interface MiscServiceRepository extends JpaRepository<MiscService, Long> {

    List<MiscService> findByCongressIdOrderByName(Long id);

    // the join aliases match the property names, so sorting by currency.currency / vatInfo.name uses these left joins
    @Query("select m from MiscService m left join m.currency currency left join m.vatInfo vatInfo where m.congress.id = :congressId and ("
        + "lower(m.name) like lower(concat(:keyword, '%')) "
        + "or lower(m.measure) like lower(concat(:keyword, '%')) "
        + "or lower(coalesce(currency.currency, '')) like lower(concat(:keyword, '%')) "
        + "or lower(coalesce(vatInfo.name, '')) like lower(concat(:keyword, '%')))")
    Page<MiscService> searchByCongressId(@Param("congressId") Long congressId, @Param("keyword") String keyword, Pageable pageable);
}
