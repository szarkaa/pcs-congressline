package hu.congressline.pcs.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

import hu.congressline.pcs.domain.Country;

public interface CountryRepository extends JpaRepository<Country, Long> {

    Optional<Country> findOneByName(String name);

    Optional<Country> findOneByCodeIgnoreCase(String code);

    Optional<Country> findOneByCodeIgnoreCaseAndIdNot(String code, Long id);

    @Query("select c from Country c where lower(c.code) like lower(concat(:keyword, '%')) "
        + "or lower(c.name) like lower(concat(:keyword, '%'))")
    Page<Country> search(@Param("keyword") String keyword, Pageable pageable);
}
