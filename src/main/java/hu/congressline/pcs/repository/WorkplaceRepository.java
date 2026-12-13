package hu.congressline.pcs.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

import hu.congressline.pcs.domain.Congress;
import hu.congressline.pcs.domain.Workplace;

public interface WorkplaceRepository extends JpaRepository<Workplace, Long> {

    String KEYWORD_MATCH =
        "lower(w.name) like lower(concat(:keyword, '%')) "
        + "or lower(coalesce(w.vatRegNumber, '')) like lower(concat(:keyword, '%')) "
        + "or lower(coalesce(w.zipCode, '')) like lower(concat(:keyword, '%')) "
        + "or lower(coalesce(w.city, '')) like lower(concat(:keyword, '%')) "
        + "or lower(coalesce(w.street, '')) like lower(concat(:keyword, '%')) "
        + "or lower(coalesce(w.phone, '')) like lower(concat(:keyword, '%')) "
        + "or lower(coalesce(w.email, '')) like lower(concat(:keyword, '%')) "
        + "or lower(coalesce(c.name, '')) like lower(concat(:keyword, '%'))";

    List<Workplace> findByCongressIdOrderByName(Long id);

    List<Workplace> findByCongressIsNullOrderByName();

    @Query("select e from Workplace e where e.congress.id = :id or e.congress is null order by e.name")
    List<Workplace> findAllForCongressId(@Param("id") Long id);

    @Query("select w from Workplace w left join w.country c where w.congress.id = :congressId and (" + KEYWORD_MATCH + ")")
    Page<Workplace> searchByCongressId(@Param("congressId") Long congressId, @Param("keyword") String keyword, Pageable pageable);

    @Query("select w from Workplace w left join w.country c where w.congress.id = :congressId and w.id in :ids and (" + KEYWORD_MATCH + ")")
    Page<Workplace> searchByCongressIdAndIdIn(
        @Param("congressId") Long congressId, @Param("ids") List<Long> ids, @Param("keyword") String keyword, Pageable pageable);

    @Query("select w from Workplace w left join w.country c where w.congress is null and (" + KEYWORD_MATCH + ")")
    Page<Workplace> searchByCongressIsNull(@Param("keyword") String keyword, Pageable pageable);

    @Query("select w from Workplace w left join w.country c "
        + "where w.congress.id = :congressId and w.id <> :excludeId and (" + KEYWORD_MATCH + ")")
    Page<Workplace> searchByCongressIdExcluding(
        @Param("congressId") Long congressId, @Param("excludeId") Long excludeId, @Param("keyword") String keyword, Pageable pageable);

    @Query("select w from Workplace w left join w.country c "
        + "where w.congress.id = :congressId and w.id <> :excludeId and w.id in :ids and (" + KEYWORD_MATCH + ")")
    Page<Workplace> searchByCongressIdAndIdInExcluding(@Param("congressId") Long congressId, @Param("excludeId") Long excludeId,
        @Param("ids") List<Long> ids, @Param("keyword") String keyword, Pageable pageable);

    Optional<Workplace> findOneByCongressAndName(Congress congress, String name);

    void deleteAllByCongressId(Long id);
}
