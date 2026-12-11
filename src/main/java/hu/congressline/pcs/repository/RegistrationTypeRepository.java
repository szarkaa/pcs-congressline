package hu.congressline.pcs.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

import hu.congressline.pcs.domain.RegistrationType;
import hu.congressline.pcs.domain.enumeration.OnlineVisibility;

public interface RegistrationTypeRepository extends JpaRepository<RegistrationType, Long> {

    List<RegistrationType> findByCongressId(Long id);

    // the join aliases match the property names, so sorting by currency.currency / vatInfo.name uses these left joins
    @Query("select r from RegistrationType r left join r.currency currency left join r.vatInfo vatInfo where r.congress.id = :congressId and ("
        + "lower(r.code) like lower(concat(:keyword, '%')) "
        + "or lower(r.name) like lower(concat(:keyword, '%')) "
        + "or lower(coalesce(currency.currency, '')) like lower(concat(:keyword, '%')) "
        + "or lower(coalesce(vatInfo.name, '')) like lower(concat(:keyword, '%')))")
    Page<RegistrationType> searchByCongressId(@Param("congressId") Long congressId, @Param("keyword") String keyword, Pageable pageable);

    List<RegistrationType> findByOnlineVisibilityAndCongressUuidAndCurrencyCurrencyOrderByOnlineOrder(OnlineVisibility visibility, String uuid, String currency);

    Optional<RegistrationType> findOneByCode(String code);

    Optional<RegistrationType> findOneByCodeAndCongressId(String code, Long congressId);

    void deleteAllByCongressId(Long id);
}
