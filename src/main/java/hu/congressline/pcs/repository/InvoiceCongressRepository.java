package hu.congressline.pcs.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

import hu.congressline.pcs.domain.Invoice;
import hu.congressline.pcs.domain.InvoiceCongress;
import hu.congressline.pcs.domain.enumeration.InvoiceType;

public interface InvoiceCongressRepository extends JpaRepository<InvoiceCongress, Long> {

    // the join aliases match the property names, so sorting by invoice.* / workplace.email uses these joins
    String SEARCH_BY_CONGRESS = "from InvoiceCongress ic join ic.invoice invoice left join ic.workplace workplace where ic.congress.id = :congressId and ("
        + "lower(coalesce(invoice.invoiceNumber, '')) like lower(concat(:keyword, '%')) "
        + "or lower(coalesce(invoice.stornoInvoiceNumber, '')) like lower(concat(:keyword, '%')) "
        + "or lower(coalesce(invoice.name1, '')) like lower(concat(:keyword, '%')) "
        + "or lower(coalesce(invoice.vatRegNumber, '')) like lower(concat(:keyword, '%')) "
        + "or lower(coalesce(workplace.email, '')) like lower(concat(:keyword, '%')))";

    List<InvoiceCongress> findByCongressId(Long id);

    @Query("select ic " + SEARCH_BY_CONGRESS)
    Page<InvoiceCongress> searchByCongressId(@Param("congressId") Long congressId, @Param("keyword") String keyword, Pageable pageable);

    @Query("select ic.id " + SEARCH_BY_CONGRESS)
    List<Long> searchIdsByCongressId(@Param("congressId") Long congressId, @Param("keyword") String keyword);

    List<InvoiceCongress> findByInvoice(Invoice invoice);

    InvoiceCongress findByInvoiceId(Long id);

    List<InvoiceCongress> findByInvoiceInvoiceTypeInAndInvoiceCreatedDateBetween(List<InvoiceType> invoiceTypes, LocalDate fromDate, LocalDate toDate);

    List<InvoiceCongress> findByInvoiceInvoiceTypeIn(List<InvoiceType> invoiceTypes, Pageable pageable);

    List<InvoiceCongress> findByInvoiceInvoiceTypeInAndCongressProgramNumberAndInvoiceCreatedDateBetweenAndInvoiceInvoiceNumberOrInvoiceStornoInvoiceNumber(
            List<InvoiceType> invoiceTypes, String programNumber, LocalDate fromDate, LocalDate toDate, String invoiceNumber, String stornoInvoiceNumber);

    List<InvoiceCongress> findByInvoiceInvoiceTypeInAndCongressProgramNumberAndInvoiceCreatedDateBetween(List<InvoiceType> invoiceTypes, String programNumber,
                                                                                                         LocalDate fromDate, LocalDate toDate);

    List<InvoiceCongress> findByInvoiceInvoiceTypeInAndInvoiceCreatedDateBetweenAndInvoiceInvoiceNumberOrInvoiceStornoInvoiceNumber(List<InvoiceType> invoiceTypes,
                                                                                                                                    LocalDate fromDate, LocalDate toDate,
                                                                                                                                    String invoiceNumber,
                                                                                                                                    String stornoInvoiceNumber);

}
