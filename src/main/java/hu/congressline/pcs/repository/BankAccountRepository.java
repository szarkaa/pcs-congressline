package hu.congressline.pcs.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import hu.congressline.pcs.domain.BankAccount;

public interface BankAccountRepository extends JpaRepository<BankAccount, Long> {

    @Query("select e from BankAccount e left join e.currency c where "
        + "lower(e.name) like lower(concat(:keyword, '%')) "
        + "or lower(e.bankName) like lower(concat(:keyword, '%')) "
        + "or lower(e.bankAddress) like lower(concat(:keyword, '%')) "
        + "or lower(e.bankAccount) like lower(concat(:keyword, '%')) "
        + "or lower(coalesce(e.swiftCode, '')) like lower(concat(:keyword, '%')) "
        + "or lower(coalesce(c.currency, '')) like lower(concat(:keyword, '%'))")
    Page<BankAccount> search(@Param("keyword") String keyword, Pageable pageable);
}
