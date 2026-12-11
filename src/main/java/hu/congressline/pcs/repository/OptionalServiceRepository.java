package hu.congressline.pcs.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import hu.congressline.pcs.domain.OptionalService;
import hu.congressline.pcs.domain.enumeration.OnlineVisibility;

public interface OptionalServiceRepository extends JpaRepository<OptionalService, Long> {

    List<OptionalService> findByCongressIdOrderByName(Long id);

    // the join aliases match the property names, so sorting by currency.currency / vatInfo.name uses these left joins
    @Query("select o from OptionalService o left join o.currency currency left join o.vatInfo vatInfo where o.congress.id = :congressId and ("
        + "lower(o.code) like lower(concat(:keyword, '%')) "
        + "or lower(o.name) like lower(concat(:keyword, '%')) "
        + "or lower(coalesce(currency.currency, '')) like lower(concat(:keyword, '%')) "
        + "or lower(coalesce(vatInfo.name, '')) like lower(concat(:keyword, '%')))")
    Page<OptionalService> searchByCongressId(@Param("congressId") Long congressId, @Param("keyword") String keyword, Pageable pageable);

    List<OptionalService> findByOnlineVisibilityAndCongressUuidAndCurrencyCurrencyOrderByOnlineOrder(OnlineVisibility visibility, String uuid, String currency);

    Optional<OptionalService> findOneByCodeAndCongressId(String code, Long congressId);

    List<OptionalService> findAllByIdIn(Set<Long> ids);

    void deleteAllByCongressId(Long id);
}
