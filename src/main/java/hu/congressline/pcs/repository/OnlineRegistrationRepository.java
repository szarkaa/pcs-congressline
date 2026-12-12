package hu.congressline.pcs.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import hu.congressline.pcs.domain.OnlineRegistration;

public interface OnlineRegistrationRepository extends JpaRepository<OnlineRegistration, Long> {

    // the country join alias matches the property name, so sorting by country.name uses this left join
    String SEARCH_BY_CONGRESS = "from OnlineRegistration o left join o.country country where o.congress.id = :congressId and ("
        + "lower(coalesce(o.lastName, '')) like lower(concat(:keyword, '%')) "
        + "or lower(coalesce(o.firstName, '')) like lower(concat(:keyword, '%')) "
        + "or lower(coalesce(o.zipCode, '')) like lower(concat(:keyword, '%')) "
        + "or lower(coalesce(o.city, '')) like lower(concat(:keyword, '%')) "
        + "or lower(coalesce(o.street, '')) like lower(concat(:keyword, '%')) "
        + "or lower(coalesce(o.phone, '')) like lower(concat(:keyword, '%')) "
        + "or lower(coalesce(o.email, '')) like lower(concat(:keyword, '%')) "
        + "or lower(coalesce(country.name, '')) like lower(concat(:keyword, '%')))";

    @Query("select o " + SEARCH_BY_CONGRESS)
    Page<OnlineRegistration> searchByCongressId(@Param("congressId") Long congressId, @Param("keyword") String keyword, Pageable pageable);

    @Query("select o.id " + SEARCH_BY_CONGRESS)
    List<Long> searchIdsByCongressId(@Param("congressId") Long congressId, @Param("keyword") String keyword);

    @EntityGraph(
        type = EntityGraph.EntityGraphType.LOAD,
        attributePaths = {
            "congress",
            "congress.bankAccounts",
            "congress.currencies",
            "congress.onlineRegCurrencies"
        }
    )
    List<OnlineRegistration> findByCongressIdOrderByDateOfAppDesc(Long id);

    @EntityGraph(
        type = EntityGraph.EntityGraphType.LOAD,
        attributePaths = {
            "congress",
            "congress.bankAccounts",
            "congress.currencies",
            "congress.onlineRegCurrencies"
        }
    )
    List<OnlineRegistration> findByPaymentTrxStatusIn(List<String> statusCodes);

    @EntityGraph(
        type = EntityGraph.EntityGraphType.LOAD,
        attributePaths = {
            "congress",
            "congress.bankAccounts",
            "congress.currencies",
            "congress.onlineRegCurrencies"
        }
    )
    Optional<OnlineRegistration> findOneByPaymentTrxId(String txId);

    @EntityGraph(
        type = EntityGraph.EntityGraphType.LOAD,
        attributePaths = {
            "congress",
            "congress.bankAccounts",
            "congress.currencies",
            "congress.onlineRegCurrencies"
        }
    )
    Optional<OnlineRegistration> findEagerById(Long id);

    @EntityGraph(
        type = EntityGraph.EntityGraphType.LOAD,
        attributePaths = {
            "congress",
            "congress.bankAccounts",
            "congress.currencies",
            "congress.onlineRegCurrencies"
        }
    )

    List<OnlineRegistration> findByIdInOrderByDateOfAppDesc(List<Long> onlineRegIdList);

    List<OnlineRegistration> findAllByRoomId(Long roomId);

    @Query("select count(e) from OnlineRegistration e where e.room.id = :roomId and e.arrivalDate <= :date and e.departureDate > :date")
    long countReservationsByRoomAndDate(@Param("roomId") Long roomId, @Param("date") LocalDate date);

}
