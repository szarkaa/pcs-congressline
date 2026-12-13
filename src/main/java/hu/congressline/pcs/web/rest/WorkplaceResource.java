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

import hu.congressline.pcs.domain.Workplace;
import hu.congressline.pcs.service.WorkplaceService;
import hu.congressline.pcs.service.dto.SimilarWorkplaceGroupDTO;
import hu.congressline.pcs.service.dto.WorkplaceDTO;
import hu.congressline.pcs.service.dto.WorkplaceMergeDTO;
import hu.congressline.pcs.web.rest.util.HeaderUtil;
import hu.congressline.pcs.web.rest.util.PaginationUtil;
import hu.congressline.pcs.web.rest.vm.WorkplaceVM;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("/api")
public class WorkplaceResource {
    private static final String ENTITY_NAME = "workplace";
    private static final String WORKPLACES_CONGRESS_PATH = "/api/workplaces/congress/";

    private final WorkplaceService workplaceService;

    @SuppressWarnings("MissingJavadocMethod")
    @PostMapping("/workplaces")
    public ResponseEntity<WorkplaceDTO> create(@Valid @RequestBody WorkplaceVM viewModel) throws URISyntaxException {
        log.debug("REST request to save workplace : {}", viewModel);
        if (viewModel.getId() != null) {
            return ResponseEntity.badRequest().headers(HeaderUtil
                .createFailureAlert(ENTITY_NAME, "idexists", "A new workplace cannot already have an ID"))
                .body(null);
        }

        Workplace result = workplaceService.save(viewModel);
        return ResponseEntity.created(new URI("/api/workplaces/" + result.getId()))
            .headers(HeaderUtil.createEntityCreationAlert(ENTITY_NAME, result.getId().toString()))
            .body(new WorkplaceDTO(result));
    }

    @SuppressWarnings("MissingJavadocMethod")
    @PutMapping("/workplaces")
    public ResponseEntity<WorkplaceDTO> update(@Valid @RequestBody WorkplaceVM viewModel) throws URISyntaxException {
        log.debug("REST request to update workplace : {}", viewModel);
        if (viewModel.getId() == null) {
            return create(viewModel);
        }
        Workplace result = workplaceService.save(viewModel);
        return ResponseEntity.ok()
            .headers(HeaderUtil.createEntityUpdateAlert(ENTITY_NAME, viewModel.getId().toString()))
            .body(new WorkplaceDTO(result));
    }

    @SuppressWarnings("MissingJavadocMethod")
    @GetMapping("/workplaces/congress/{congressId}")
    public List<WorkplaceDTO> getAllOnlyByCongressId(@PathVariable Long congressId) {
        log.debug("REST request to get all workplaces by congress id: {}", congressId);
        return workplaceService.findByCongressId(congressId).stream().map(WorkplaceDTO::new).toList();
    }

    @SuppressWarnings("MissingJavadocMethod")
    @GetMapping("/workplaces/congress/{congressId}/page")
    public ResponseEntity<List<WorkplaceDTO>> getPageByCongressId(
            @PathVariable Long congressId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) List<Long> ids,
            @PageableDefault(size = 20, sort = "name") Pageable pageable) throws URISyntaxException {
        log.debug("REST request to get a page of workplaces by congress id: {}, keyword: {}, ids: {}", congressId, keyword, ids);
        Page<Workplace> page = workplaceService.findPageByCongressId(congressId, keyword, ids, pageable);
        List<WorkplaceDTO> dtos = page.getContent().stream().map(WorkplaceDTO::new).toList();
        HttpHeaders headers = PaginationUtil.generatePaginationHttpHeaders(page, WORKPLACES_CONGRESS_PATH + congressId + "/page");
        return new ResponseEntity<>(dtos, headers, HttpStatus.OK);
    }

    @SuppressWarnings("MissingJavadocMethod")
    @GetMapping("/workplaces/congress/{congressId}/similar")
    public List<SimilarWorkplaceGroupDTO> getSimilarNameGroups(@PathVariable Long congressId) {
        log.debug("REST request to get the groups of similarly named workplaces by congress id: {}", congressId);
        return workplaceService.findSimilarNameGroups(congressId);
    }

    @SuppressWarnings("MissingJavadocMethod")
    @GetMapping("/workplaces/congress/{congressId}/page/excluding/{excludeId}")
    public ResponseEntity<List<WorkplaceDTO>> getPageByCongressIdExcluding(
            @PathVariable Long congressId,
            @PathVariable Long excludeId,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) List<Long> ids,
            @PageableDefault(size = 20, sort = "name") Pageable pageable) throws URISyntaxException {
        log.debug("REST request to get a page of workplaces by congress id: {} excluding id: {}, keyword: {}, ids: {}", congressId, excludeId, keyword, ids);
        Page<Workplace> page = workplaceService.findPageByCongressIdExcluding(congressId, excludeId, keyword, ids, pageable);
        List<WorkplaceDTO> dtos = page.getContent().stream().map(WorkplaceDTO::new).toList();
        HttpHeaders headers = PaginationUtil.generatePaginationHttpHeaders(
            page, WORKPLACES_CONGRESS_PATH + congressId + "/page/excluding/" + excludeId);
        return new ResponseEntity<>(dtos, headers, HttpStatus.OK);
    }

    @SuppressWarnings("MissingJavadocMethod")
    @GetMapping("/workplaces/all/congress/{id}")
    public List<WorkplaceDTO> getAllWorkplacesForCongressId(@PathVariable Long id) {
        log.debug("REST request to get all workplaces for null congress and congress id");
        return workplaceService.findAllForCongressId(id).stream().map(WorkplaceDTO::new).toList();
    }

    @SuppressWarnings("MissingJavadocMethod")
    @GetMapping("/workplaces/{id}")
    public ResponseEntity<WorkplaceDTO> getById(@PathVariable Long id) {
        log.debug("REST request to get Workplace : {}", id);
        return workplaceService.findById(id)
            .map(result -> new ResponseEntity<>(new WorkplaceDTO(result), HttpStatus.OK))
            .orElse(new ResponseEntity<>(HttpStatus.NOT_FOUND));
    }

    @SuppressWarnings("MissingJavadocMethod")
    @DeleteMapping("/workplaces/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        log.debug("REST request to delete Workplace : {}", id);
        try {
            workplaceService.delete(id);
            return ResponseEntity.ok().headers(HeaderUtil.createEntityDeletionAlert(ENTITY_NAME, id.toString())).build();
        } catch (DataIntegrityViolationException e) {
            log.debug("Constration violation exception during delete operation.", e);
            return ResponseEntity.badRequest().headers(HeaderUtil.createDeleteConstraintViolationAlert(ENTITY_NAME, e)).body(null);
        }
    }

    @SuppressWarnings("MissingJavadocMethod")
    @PostMapping("/workplaces/merge")
    public ResponseEntity<Void> merge(@Valid @RequestBody WorkplaceMergeDTO workplaceMergeDTO) {
        log.debug("REST request to merge Workplace id : {}", workplaceMergeDTO.getWorkplaceId());
        workplaceService.merge(workplaceMergeDTO.getWorkplaceId(), workplaceMergeDTO.getMergingWorkplaceIdList());
        return ResponseEntity.ok().headers(HeaderUtil.createAlert("pcsApp.workplace.merged", workplaceMergeDTO.getWorkplaceId().toString())).build();
    }
}
