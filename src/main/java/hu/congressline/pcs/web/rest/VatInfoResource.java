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

import hu.congressline.pcs.domain.enumeration.ChargeableItemType;
import hu.congressline.pcs.service.VatInfoService;
import hu.congressline.pcs.service.dto.VatInfoDTO;
import hu.congressline.pcs.web.rest.util.HeaderUtil;
import hu.congressline.pcs.web.rest.util.PaginationUtil;
import hu.congressline.pcs.web.rest.vm.VatInfoVM;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("/api")
public class VatInfoResource {
    private static final String ENTITY_NAME = "vatInfo";
    private static final String VAT_INFOS_CONGRESS_PATH = "/api/vat-infos/congress/";

    private final VatInfoService vatInfoService;

    @SuppressWarnings("MissingJavadocMethod")
    @PostMapping("/vat-infos")
    public ResponseEntity<VatInfoDTO> create(@Valid @RequestBody VatInfoVM vm) throws URISyntaxException {
        log.debug("REST request to save VatInfo : {}", vm);
        if (vm.getId() != null) {
            return ResponseEntity.badRequest().headers(HeaderUtil
                .createFailureAlert(ENTITY_NAME, "idexists", "A new vatInfo cannot already have an ID")).body(null);
        }
        VatInfoDTO result = vatInfoService.save(vm);
        return ResponseEntity.created(new URI("/api/vat-infos/" + result.getId()))
            .headers(HeaderUtil.createEntityCreationAlert(ENTITY_NAME, result.getId().toString()))
            .body(result);
    }

    @SuppressWarnings("MissingJavadocMethod")
    @PutMapping("/vat-infos")
    public ResponseEntity<VatInfoDTO> update(@Valid @RequestBody VatInfoVM vm) throws URISyntaxException {
        log.debug("REST request to update VatInfo : {}", vm);
        if (vm.getId() == null) {
            return create(vm);
        }
        VatInfoDTO result = vatInfoService.save(vm);
        return ResponseEntity.ok()
            .headers(HeaderUtil.createEntityUpdateAlert(ENTITY_NAME, vm.getId().toString()))
            .body(result);
    }

    @SuppressWarnings("MissingJavadocMethod")
    @GetMapping("/vat-infos")
    public List<VatInfoDTO> getAll() {
        log.debug("REST request to get all VatInfos");
        return vatInfoService.findAll();
    }

    @SuppressWarnings("MissingJavadocMethod")
    @GetMapping("/vat-infos/{id}")
    public ResponseEntity<VatInfoDTO> getById(@PathVariable Long id) {
        log.debug("REST request to get VatInfo : {}", id);
        return vatInfoService.findById(id)
            .map(result -> new ResponseEntity<>(result, HttpStatus.OK))
            .orElse(new ResponseEntity<>(HttpStatus.NOT_FOUND));
    }

    @SuppressWarnings("MissingJavadocMethod")
    @GetMapping("/vat-infos/congress/{id}")
    public List<VatInfoDTO> getAllByCongressId(@PathVariable Long id) {
        log.debug("REST request to get all VatInfos by congress id");
        return vatInfoService.findAllByCongressId(id);
    }

    @SuppressWarnings("MissingJavadocMethod")
    @GetMapping("/vat-infos/congress/{congressId}/page")
    public ResponseEntity<List<VatInfoDTO>> getPageByCongressId(@PathVariable Long congressId,
            @RequestParam(required = false) String keyword,
            @PageableDefault(size = 15, sort = "name") Pageable pageable) throws URISyntaxException {
        log.debug("REST request to get a page of VatInfos by congress id: {}, keyword: {}", congressId, keyword);
        Page<VatInfoDTO> page = vatInfoService.findPageByCongressId(congressId, keyword, pageable);
        HttpHeaders headers = PaginationUtil.generatePaginationHttpHeaders(page, VAT_INFOS_CONGRESS_PATH + congressId + "/page");
        return new ResponseEntity<>(page.getContent(), headers, HttpStatus.OK);
    }

    @SuppressWarnings("MissingJavadocMethod")
    @GetMapping("/vat-infos/all/congress/{id}")
    public List<VatInfoDTO> getAllForCongressId(@PathVariable Long id) {
        log.debug("REST request to get all VatInfos for null congress and congress id");
        return vatInfoService.findAllForCongressId(id);
    }

    @SuppressWarnings("MissingJavadocMethod")
    @GetMapping("/vat-infos/all/congress/{id}/item-type/{itemType}")
    public List<VatInfoDTO> getAllForCongressIdAndItemType(@PathVariable Long id, @PathVariable ChargeableItemType itemType) {
        log.debug("REST request to get all VatInfos for null congress and congress id and item type");
        return vatInfoService.findAllForCongressIdAndItemType(id, itemType);
    }

    @SuppressWarnings("MissingJavadocMethod")
    @DeleteMapping("/vat-infos/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        log.debug("REST request to delete VatInfo : {}", id);
        try {
            vatInfoService.delete(id);
            return ResponseEntity.ok().headers(HeaderUtil.createEntityDeletionAlert(ENTITY_NAME, id.toString())).build();
        } catch (DataIntegrityViolationException e) {
            log.debug("Constraint violation exception during delete operation.", e);
            return ResponseEntity.badRequest().headers(HeaderUtil.createDeleteConstraintViolationAlert(ENTITY_NAME, e)).body(null);
        }
    }

}
