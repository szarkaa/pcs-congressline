package hu.congressline.pcs.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

import hu.congressline.pcs.domain.GroupDiscountPayment;

public interface GroupDiscountPaymentRepository extends JpaRepository<GroupDiscountPayment, Long> {

    @EntityGraph(
        type = EntityGraph.EntityGraphType.LOAD,
        attributePaths = {
            "congress",
            "congress.bankAccounts",
            "congress.currencies",
            "congress.onlineRegCurrencies",
            "payingGroup.payingGroupItems"
        }
    )
    @Override
    Optional<GroupDiscountPayment> findById(Long id);

    @EntityGraph(
        type = EntityGraph.EntityGraphType.LOAD,
        attributePaths = {
            "congress",
            "congress.bankAccounts",
            "congress.currencies",
            "congress.onlineRegCurrencies",
            "payingGroup.payingGroupItems"
        }
    )
    List<GroupDiscountPayment> findByCongressIdOrderByDateOfPaymentDesc(Long id);

    @EntityGraph(
        type = EntityGraph.EntityGraphType.LOAD,
        attributePaths = {
            "congress",
            "congress.bankAccounts",
            "congress.currencies",
            "congress.onlineRegCurrencies",
            "payingGroup.payingGroupItems"
        }
    )
    List<GroupDiscountPayment> findByPayingGroupIdOrderByDateOfPaymentDesc(Long id);

    // the join aliases match the property names, so sorting by payingGroup.name / currency.currency uses these left joins
    @Query("select p from GroupDiscountPayment p left join p.payingGroup payingGroup left join p.currency currency where p.congress.id = :congressId and ("
        + "lower(coalesce(payingGroup.name, '')) like lower(concat(:keyword, '%')) "
        + "or lower(coalesce(currency.currency, '')) like lower(concat(:keyword, '%')))")
    Page<GroupDiscountPayment> searchByCongressId(@Param("congressId") Long congressId, @Param("keyword") String keyword, Pageable pageable);
}
