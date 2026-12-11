package hu.congressline.pcs.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

import hu.congressline.pcs.domain.OnlineRegCustomQuestion;

public interface OnlineRegCustomQuestionRepository extends JpaRepository<OnlineRegCustomQuestion, Long> {

    List<OnlineRegCustomQuestion> findAllByCongressIdOrderByQuestionOrder(Long id);

    List<OnlineRegCustomQuestion> findAllByCongressUuidAndCurrencyCurrencyOrderByQuestionOrder(String uuid, String currency);

    List<OnlineRegCustomQuestion> findAllByCongressIdAndCurrencyCurrencyOrderByQuestionOrder(Long id, String currency);

    @Query("select q from OnlineRegCustomQuestion q left join q.currency c where q.congress.id = :congressId and ("
        + "lower(coalesce(q.question, '')) like lower(concat(:keyword, '%')) "
        + "or lower(coalesce(c.currency, '')) like lower(concat(:keyword, '%')))")
    Page<OnlineRegCustomQuestion> searchByCongressId(@Param("congressId") Long congressId, @Param("keyword") String keyword, Pageable pageable);

    void deleteAllByCongressId(Long id);

}
