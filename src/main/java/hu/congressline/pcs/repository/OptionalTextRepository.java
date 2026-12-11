package hu.congressline.pcs.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

import hu.congressline.pcs.domain.OptionalText;

public interface OptionalTextRepository extends JpaRepository<OptionalText, Long> {

    List<OptionalText> findAllByCongressId(Long id);

    @Query("select o from OptionalText o where o.congress.id = :congressId and lower(o.name) like lower(concat(:keyword, '%'))")
    Page<OptionalText> searchByCongressId(@Param("congressId") Long congressId, @Param("keyword") String keyword, Pageable pageable);

    void deleteAllByCongressId(Long id);
}
