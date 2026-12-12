package hu.congressline.pcs.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

import hu.congressline.pcs.domain.PayingGroupItem;
import hu.congressline.pcs.domain.enumeration.ChargeableItemType;

public interface PayingGroupItemRepository extends JpaRepository<PayingGroupItem, Long> {

    List<PayingGroupItem> findAllByChargeableItemTypeAndPayingGroupCongressId(ChargeableItemType chargeableItemType, Long id);

    List<PayingGroupItem> findAllByPayingGroupId(Long id);

    @Query("select i from PayingGroupItem i where i.payingGroup.id = :payingGroupId and lower(i.name) like lower(concat(:keyword, '%'))")
    Page<PayingGroupItem> searchByPayingGroupId(@Param("payingGroupId") Long payingGroupId, @Param("keyword") String keyword, Pageable pageable);

    void deleteAllByPayingGroupId(Long id);

    PayingGroupItem findByid(Long id);
}
