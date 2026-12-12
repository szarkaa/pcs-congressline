package hu.congressline.pcs.web.rest;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;

import hu.congressline.pcs.service.GroupDiscountPaymentService;
import hu.congressline.pcs.service.dto.GroupDiscountPaymentDTO;
import hu.congressline.pcs.web.rest.util.HeaderUtil;
import hu.congressline.pcs.web.rest.util.PaginationUtil;
import hu.congressline.pcs.web.rest.vm.GroupDiscountPaymentVM;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("/api")
public class GroupDiscountPaymentResource {
    private static final String ENTITY_NAME = "groupDiscountPayment";

    private final GroupDiscountPaymentService groupDiscountPaymentService;

    @SuppressWarnings("MissingJavadocMethod")
    @PostMapping("/group-discount-payments")
    public ResponseEntity<GroupDiscountPaymentDTO> create(@Valid @RequestBody GroupDiscountPaymentVM vm) throws URISyntaxException {
        log.debug("REST request to save GroupDiscountPayment : {}", vm);
        if (vm.getId() != null) {
            return ResponseEntity.badRequest().headers(HeaderUtil
                .createFailureAlert(ENTITY_NAME, "idexists", "A new vm cannot already have an ID"))
                .body(null);
        }
        GroupDiscountPaymentDTO result = groupDiscountPaymentService.save(vm);
        return ResponseEntity.created(new URI("/api/group-discount-payments/" + result.getId()))
            .headers(HeaderUtil.createEntityCreationAlert(ENTITY_NAME, result.getId().toString()))
            .body(result);
    }

    @SuppressWarnings("MissingJavadocMethod")
    @PutMapping("/group-discount-payments")
    public ResponseEntity<GroupDiscountPaymentDTO> update(@Valid @RequestBody GroupDiscountPaymentVM vm) throws URISyntaxException {
        log.debug("REST request to update GroupDiscountPayment : {}", vm);
        if (vm.getId() == null) {
            return create(vm);
        }
        GroupDiscountPaymentDTO result = groupDiscountPaymentService.save(vm);
        return ResponseEntity.ok()
            .headers(HeaderUtil.createEntityUpdateAlert(ENTITY_NAME, vm.getId().toString()))
            .body(result);
    }

    @SuppressWarnings("MissingJavadocMethod")
    @GetMapping("/group-discount-payments/congress/{id}")
    public List<GroupDiscountPaymentDTO> getAllByCongressId(@PathVariable Long id) {
        log.debug("REST request to get all GroupDiscountPayments by congress id: {}", id);
        return groupDiscountPaymentService.findByCongressId(id);
    }

    @SuppressWarnings("MissingJavadocMethod")
    @GetMapping("/group-discount-payments/congress/{id}/page")
    public ResponseEntity<List<GroupDiscountPaymentDTO>> getPageByCongressId(@PathVariable Long id, @RequestParam(required = false) String keyword,
            @PageableDefault(size = 15, sort = "dateOfPayment", direction = Sort.Direction.DESC) Pageable pageable) throws URISyntaxException {
        log.debug("REST request to get a page of GroupDiscountPayments by congress id: {}, keyword: {}", id, keyword);
        Page<GroupDiscountPaymentDTO> page = groupDiscountPaymentService.findPageByCongressId(id, keyword, pageable);
        HttpHeaders headers = PaginationUtil.generatePaginationHttpHeaders(page, "/api/group-discount-payments/congress/" + id + "/page");
        return new ResponseEntity<>(page.getContent(), headers, HttpStatus.OK);
    }

    @SuppressWarnings("MissingJavadocMethod")
    @GetMapping("/group-discount-payments/paying-group/{id}")
    public List<GroupDiscountPaymentDTO> getAllByPayingGroupId(@PathVariable Long id) {
        log.debug("REST request to get all GroupDiscountPayments by paying group id: {}", id);
        return groupDiscountPaymentService.findByPayingGroupId(id);
    }

    @SuppressWarnings("MissingJavadocMethod")
    @GetMapping("/group-discount-payments/{id}")
    public ResponseEntity<GroupDiscountPaymentDTO> getById(@PathVariable Long id) {
        log.debug("REST request to get GroupDiscountPayment : {}", id);
        return groupDiscountPaymentService.findById(id)
            .map(result -> new ResponseEntity<>(result, HttpStatus.OK))
            .orElse(new ResponseEntity<>(HttpStatus.NOT_FOUND));
    }

    @SuppressWarnings("MissingJavadocMethod")
    @DeleteMapping("/group-discount-payments/{id}")
    public ResponseEntity<Void> deleteGroupDiscountPayment(@PathVariable Long id) {
        log.debug("REST request to delete GroupDiscountPayment : {}", id);
        groupDiscountPaymentService.delete(id);
        return ResponseEntity.ok().headers(HeaderUtil.createEntityDeletionAlert(ENTITY_NAME, id.toString())).build();
    }

}
