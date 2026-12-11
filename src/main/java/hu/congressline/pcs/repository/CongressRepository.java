package hu.congressline.pcs.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

import hu.congressline.pcs.domain.Congress;

public interface CongressRepository extends JpaRepository<Congress, Long> {

    @Query("select distinct congress from Congress congress left join fetch congress.currencies left join fetch congress.onlineRegCurrencies left join fetch congress.bankAccounts")
    List<Congress> findAllWithEagerRelationships();

    @Query("select congress from Congress congress left join fetch congress.currencies left join fetch congress.onlineRegCurrencies "
            + "left join fetch congress.bankAccounts where congress.id =:id")
    Optional<Congress> findOneEagerlyById(@Param("id") Long id);

    @Query("select distinct congress from Congress congress left join fetch congress.currencies left join fetch congress.onlineRegCurrencies "
            + "left join fetch congress.bankAccounts where congress.id in :ids")
    List<Congress> findAllEagerlyByIdIn(@Param("ids") List<Long> ids);

    @Query("select c from Congress c where "
        + "lower(c.meetingCode) like lower(concat(:keyword, '%')) "
        + "or lower(c.name) like lower(concat(:keyword, '%')) "
        + "or lower(coalesce(c.contactPerson, '')) like lower(concat(:keyword, '%')) "
        + "or lower(coalesce(c.contactEmail, '')) like lower(concat(:keyword, '%')) "
        + "or lower(coalesce(c.migratedFromCongressCode, '')) like lower(concat(:keyword, '%'))")
    Page<Congress> search(@Param("keyword") String keyword, Pageable pageable);

    Optional<Congress> findOneByMeetingCode(String meetingCode);

    Optional<Congress> findOneByUuid(String uuid);
}
