package hu.congressline.pcs.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

import hu.congressline.pcs.domain.OnlineRegDiscountCode;
import hu.congressline.pcs.domain.enumeration.ChargeableItemType;

public interface OnlineRegDiscountCodeRepository extends JpaRepository<OnlineRegDiscountCode, Long> {

    List<OnlineRegDiscountCode> findAllByDiscountTypeAndCongressId(ChargeableItemType chargeableItemType, Long id);

    List<OnlineRegDiscountCode> findAllByCongressId(Long id);

    @Query("select d from OnlineRegDiscountCode d where d.congress.id = :congressId and lower(d.code) like lower(concat(:keyword, '%'))")
    Page<OnlineRegDiscountCode> searchByCongressId(@Param("congressId") Long congressId, @Param("keyword") String keyword, Pageable pageable);

    Long countAllByCongressId(Long id);

    Optional<OnlineRegDiscountCode> findOneByCongressUuidAndCode(String uuid, String code);

    void deleteAllByCongressId(Long id);
}
