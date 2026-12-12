package hu.congressline.pcs.web.rest;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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

import hu.congressline.pcs.domain.PayingGroupItem;
import hu.congressline.pcs.domain.enumeration.ChargeableItemType;
import hu.congressline.pcs.service.PayingGroupItemService;
import hu.congressline.pcs.service.dto.PayingGroupItemDTO;
import hu.congressline.pcs.web.rest.util.HeaderUtil;
import hu.congressline.pcs.web.rest.util.PaginationUtil;
import hu.congressline.pcs.web.rest.vm.PayingGroupItemVM;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("/api")
public class PayingGroupItemResource {
    private static final String ENTITY_NAME = "payingGroupItem";

    private final PayingGroupItemService service;

    @SuppressWarnings("MissingJavadocMethod")
    @PostMapping("/paying-group-items")
    public ResponseEntity<PayingGroupItemDTO> create(@Valid @RequestBody PayingGroupItemVM viewModel) throws URISyntaxException {
        log.debug("REST request to save paying group item : {}", viewModel);
        if (viewModel.getId() != null) {
            return ResponseEntity.badRequest()
                .headers(HeaderUtil.createFailureAlert(ENTITY_NAME, "idexists", "A new paying group item cannot already have an ID"))
                .body(null);
        }
        PayingGroupItem result = service.save(viewModel);
        return ResponseEntity.created(new URI("/api/paying-group-items/" + result.getId()))
            .headers(HeaderUtil.createEntityCreationAlert(ENTITY_NAME, result.getId().toString()))
            .body(new PayingGroupItemDTO(result));
    }

    @SuppressWarnings("MissingJavadocMethod")
    @PutMapping("/paying-group-items")
    public ResponseEntity<PayingGroupItemDTO> update(@Valid @RequestBody PayingGroupItemVM viewModel) throws URISyntaxException {
        log.debug("REST request to update paying group item : {}", viewModel);
        if (viewModel.getId() == null) {
            return create(viewModel);
        }

        PayingGroupItem result = service.save(viewModel);
        return ResponseEntity.ok()
            .headers(HeaderUtil.createEntityUpdateAlert(ENTITY_NAME, viewModel.getId().toString()))
            .body(new PayingGroupItemDTO(result));
    }

    @SuppressWarnings("MissingJavadocMethod")
    @RequestMapping("/paying-group/{id}/paying-group-items")
    public List<PayingGroupItemDTO> getAllByPayingGroupId(@PathVariable Long id) {
        log.debug("REST request to get all paying group items by paying group id: {}", id);
        return service.findAllByPayingGroupId(id).stream().map(PayingGroupItemDTO::new).toList();
    }

    @SuppressWarnings("MissingJavadocMethod")
    @GetMapping("/paying-group/{id}/paying-group-items/page")
    public ResponseEntity<List<PayingGroupItemDTO>> getPageByPayingGroupId(@PathVariable Long id, @RequestParam(required = false) String keyword,
            @PageableDefault(size = 15, sort = "name") Pageable pageable) throws URISyntaxException {
        log.debug("REST request to get a page of paying group items by paying group id: {}, keyword: {}", id, keyword);
        Page<PayingGroupItem> page = service.findPageByPayingGroupId(id, keyword, pageable);
        List<PayingGroupItemDTO> dtos = page.getContent().stream().map(PayingGroupItemDTO::new).toList();
        HttpHeaders headers = PaginationUtil.generatePaginationHttpHeaders(page, "/api/paying-group/" + id + "/paying-group-items/page");
        return new ResponseEntity<>(dtos, headers, HttpStatus.OK);
    }

    @SuppressWarnings("MissingJavadocMethod")
    @RequestMapping("/congress/{id}/paying-group/paying-group-items/{itemType}")
    public List<PayingGroupItemDTO> getAllByCongressId(@PathVariable Long id, @PathVariable ChargeableItemType itemType) {
        log.debug("REST request to get all paying group items by congress id: {} and itemType: {}", id, itemType);
        return service.findAllByItemTypeAndCongressId(itemType, id).stream().map(PayingGroupItemDTO::new).toList();
    }

    @SuppressWarnings("MissingJavadocMethod")
    @RequestMapping("/paying-group-items/{id}")
    public ResponseEntity<PayingGroupItemDTO> getById(@PathVariable Long id) {
        log.debug("REST request to get paying group item : {}", id);
        return service.findById(id)
            .map(result -> new ResponseEntity<>(new PayingGroupItemDTO(result), HttpStatus.OK))
            .orElse(new ResponseEntity<>(HttpStatus.NOT_FOUND));
    }

    @SuppressWarnings("MissingJavadocMethod")
    @DeleteMapping("/paying-group-items/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        log.debug("REST request to delete paying group item : {}", id);
        try {
            service.delete(id);
            return ResponseEntity.ok().headers(HeaderUtil.createEntityDeletionAlert(ENTITY_NAME, id.toString())).build();
        } catch (DataIntegrityViolationException e) {
            log.debug("Constraint violation exception during delete operation.", e);
            return ResponseEntity.badRequest().headers(HeaderUtil.createDeleteConstraintViolationAlert(ENTITY_NAME, e)).body(null);
        }

    }

}
