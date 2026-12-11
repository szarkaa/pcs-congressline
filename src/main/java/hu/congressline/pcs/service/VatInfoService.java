package hu.congressline.pcs.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

import hu.congressline.pcs.domain.VatInfo;
import hu.congressline.pcs.domain.enumeration.ChargeableItemType;
import hu.congressline.pcs.repository.VatInfoRepository;
import hu.congressline.pcs.service.dto.VatInfoDTO;
import hu.congressline.pcs.web.rest.vm.VatInfoVM;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
@Service
@Transactional
public class VatInfoService {

    private final VatInfoRepository vatInfoRepository;
    private final CongressService congressService;

    @SuppressWarnings("MissingJavadocMethod")
    public VatInfoDTO save(VatInfoVM viewModel) {
        log.debug("Request to save VatInfoVM : {}", viewModel);
        VatInfo vatInfo = viewModel.getId() != null ? getById(viewModel.getId()) : new VatInfo();
        vatInfo.setName(viewModel.getName());
        vatInfo.setVat(viewModel.getVat());
        vatInfo.setSzj(viewModel.getSzj());
        vatInfo.setChargeableItemType(viewModel.getChargeableItemType());
        vatInfo.setVatRateType(viewModel.getVatRateType());
        vatInfo.setVatExceptionReason(viewModel.getVatExceptionReason());
        vatInfo.setCongress(viewModel.getCongressId() != null ? congressService.getById(viewModel.getCongressId()) : null);
        // DTO is built here, inside the open transaction/session - returning the raw
        // entity (or building the DTO later in the controller) would fail serializing
        // vatInfo.congress's lazy collections once the session closes (open-in-view: false).
        return new VatInfoDTO(vatInfoRepository.save(vatInfo));
    }

    @SuppressWarnings("MissingJavadocMethod")
    @Transactional(readOnly = true)
    public List<VatInfoDTO> findAll() {
        log.debug("Request to get all VatInfos");
        return vatInfoRepository.findAll().stream().map(VatInfoDTO::new).toList();
    }

    @SuppressWarnings("MissingJavadocMethod")
    @Transactional(readOnly = true)
    public Optional<VatInfoDTO> findById(Long id) {
        log.debug("Request to find VatInfo : {}", id);
        return id != null ? vatInfoRepository.findById(id).map(VatInfoDTO::new) : Optional.empty();
    }

    @SuppressWarnings("MissingJavadocMethod")
    @Transactional(readOnly = true)
    public VatInfo getById(Long id) {
        log.debug("Request to get VatInfo : {}", id);
        return vatInfoRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("VatInfo not found by id: " + id));
    }

    @SuppressWarnings("MissingJavadocMethod")
    @Transactional(readOnly = true)
    public List<VatInfoDTO> findAllByCongressId(Long id) {
        log.debug("Request to get all VatInfos by Congress id");
        List<VatInfo> result;
        if (id == null || id.equals(0L)) {
            result = vatInfoRepository.findByCongressIsNull();
        } else {
            result = vatInfoRepository.findByCongressId(id);
        }
        return result.stream().map(VatInfoDTO::new).toList();
    }

    @SuppressWarnings("MissingJavadocMethod")
    @Transactional(readOnly = true)
    public Page<VatInfoDTO> findPageByCongressId(Long id, String keyword, Pageable pageable) {
        log.debug("Request to get a page of VatInfos by congress id: {}, keyword: {}", id, keyword);
        String effectiveKeyword = keyword == null ? "" : keyword;
        Page<VatInfo> page = id == null || id.equals(0L)
            ? vatInfoRepository.searchByCongressIsNull(effectiveKeyword, pageable)
            : vatInfoRepository.searchByCongressId(id, effectiveKeyword, pageable);
        return page.map(VatInfoDTO::new);
    }

    @SuppressWarnings("MissingJavadocMethod")
    @Transactional(readOnly = true)
    public List<VatInfoDTO> findAllForCongressId(Long id) {
        log.debug("Request to get all VatInfos by Congress id and the ones with congress null value");
        return vatInfoRepository.findAllForCongressId(id).stream().map(VatInfoDTO::new).toList();
    }

    @SuppressWarnings("MissingJavadocMethod")
    @Transactional(readOnly = true)
    public List<VatInfoDTO> findAllForCongressIdAndItemType(Long id, ChargeableItemType itemType) {
        log.debug("Request to get all VatInfos by itemType and Congress id and the ones with congress null value");
        return vatInfoRepository.findAllForCongressIdAndItemType(id, itemType).stream().map(VatInfoDTO::new).toList();
    }

    @SuppressWarnings("MissingJavadocMethod")
    public void delete(Long id) {
        log.debug("Request to delete VatInfo : {}", id);
        vatInfoRepository.deleteById(id);
    }
}
