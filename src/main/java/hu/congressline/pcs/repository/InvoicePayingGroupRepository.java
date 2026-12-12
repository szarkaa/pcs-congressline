package hu.congressline.pcs.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import hu.congressline.pcs.domain.InvoicePayingGroup;
import hu.congressline.pcs.domain.enumeration.InvoiceType;

public interface InvoicePayingGroupRepository extends JpaRepository<InvoicePayingGroup, Long> {

    Optional<InvoicePayingGroup> findByInvoiceId(Long id);

    List<InvoicePayingGroup> findByPayingGroupCongressId(Long id);

    // the join aliases match the property names, so sorting by invoice.* / payingGroup.name uses these joins
    @Query("select ipg from InvoicePayingGroup ipg join ipg.invoice invoice join ipg.payingGroup payingGroup where payingGroup.congress.id = :congressId and ("
        + "lower(coalesce(invoice.invoiceNumber, '')) like lower(concat(:keyword, '%')) "
        + "or lower(coalesce(invoice.stornoInvoiceNumber, '')) like lower(concat(:keyword, '%')) "
        + "or lower(coalesce(invoice.name1, '')) like lower(concat(:keyword, '%')) "
        + "or lower(coalesce(payingGroup.name, '')) like lower(concat(:keyword, '%')))")
    Page<InvoicePayingGroup> searchByCongressId(@Param("congressId") Long congressId, @Param("keyword") String keyword, Pageable pageable);

    List<InvoicePayingGroup> findByInvoiceInvoiceTypeInAndInvoiceCreatedDateBetween(List<InvoiceType> invoiceTypes, LocalDate fromDate, LocalDate toDate);

    List<InvoicePayingGroup> findByInvoiceInvoiceTypeIn(List<InvoiceType> invoiceTypes, Pageable pageable);

    List<InvoicePayingGroup> findByInvoiceInvoiceTypeInAndPayingGroupCongressProgramNumberAndInvoiceCreatedDateBetweenAndInvoiceInvoiceNumberOrInvoiceStornoInvoiceNumber(
            List<InvoiceType> invoiceTypes, String programNumber, LocalDate fromDate, LocalDate toDate, String invoiceNumber, String stornoInvoiceNumber);

    List<InvoicePayingGroup> findByInvoiceInvoiceTypeInAndPayingGroupCongressProgramNumberAndInvoiceCreatedDateBetween(List<InvoiceType> invoiceTypes, String programNumber,
                                                                                                                       LocalDate fromDate, LocalDate toDate);

    List<InvoicePayingGroup> findByInvoiceInvoiceTypeInAndInvoiceCreatedDateBetweenAndInvoiceInvoiceNumberOrInvoiceStornoInvoiceNumber(
            List<InvoiceType> invoiceTypes, LocalDate fromDate, LocalDate toDate, String invoiceNumber, String stornoInvoiceNumber);
}
