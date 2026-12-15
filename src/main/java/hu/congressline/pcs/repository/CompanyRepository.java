package hu.congressline.pcs.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.Optional;

import hu.congressline.pcs.domain.Company;
import jakarta.persistence.LockModeType;

public interface CompanyRepository extends JpaRepository<Company, Long> {

    /**
     * Loads the company profile with a database row lock ({@code SELECT ... FOR UPDATE}) held until the surrounding transaction ends.
     * Used for invoice number generation: concurrent transactions queue up here, so each one reads the counter
     * committed by the previous one, and numbers can't be handed out twice.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Company> findFirstByOrderByIdAsc();
}
