package hu.congressline.pcs.web.rest;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URISyntaxException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import hu.congressline.pcs.domain.OnlineRegistration;
import hu.congressline.pcs.domain.OnlineRegistrationCustomAnswer;
import hu.congressline.pcs.domain.PcsFile;
import hu.congressline.pcs.domain.Registration;
import hu.congressline.pcs.repository.OnlineRegistrationCustomAnswerRepository;
import hu.congressline.pcs.service.OnlineRegPdfService;
import hu.congressline.pcs.service.OnlineRegService;
import hu.congressline.pcs.service.PcsFileService;
import hu.congressline.pcs.service.dto.OnlineRegistrationDTO;
import hu.congressline.pcs.web.rest.util.HeaderUtil;
import hu.congressline.pcs.web.rest.util.PaginationUtil;
import hu.congressline.pcs.web.rest.vm.OnlineRegFilterVM;
import hu.congressline.pcs.web.rest.vm.OnlineRegistrationVM;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import static hu.congressline.pcs.service.util.ServiceUtil.normalizeForFilename;

@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("/api")
public class BackendOnlineRegResource {
    private static final String ENTITY_NAME = "backendOnlineReg";

    private final PcsFileService pcsFileService;
    private final OnlineRegService onlineRegService;
    private final OnlineRegPdfService onlineRegPdfService;
    private final OnlineRegistrationCustomAnswerRepository orcaRepository;

    @SuppressWarnings("MissingJavadocMethod")
    @PostMapping("/backend-online-regs")
    public ResponseEntity<Registration> acceptOnlineReg(@Valid @RequestBody OnlineRegistrationVM onlineReg) {
        log.debug("REST request to accept online registrations : {}", onlineReg);
        Registration result = onlineRegService.accept(onlineReg);
        return ResponseEntity.ok()
            .headers(HeaderUtil.createEntityCreationAlert(ENTITY_NAME, result.getRegId().toString()))
            .body(result);
    }

    @SuppressWarnings("MissingJavadocMethod")
    @PostMapping("/backend-online-regs/confirmation/all")
    public ResponseEntity<Void> acceptAllOnlineReg(@Valid @RequestBody OnlineRegFilterVM onlineRegFilter) {
        log.debug("REST request to accept all selected online registrations");
        onlineRegService.acceptAll(onlineRegFilter);
        return ResponseEntity.ok()
            .headers(HeaderUtil.createEntityUpdateAlert(ENTITY_NAME, String.valueOf(onlineRegFilter.getOnlineRegIdList().size())))
            .build();
    }

    @SuppressWarnings("MissingJavadocMethod")
    @PostMapping("/backend-online-regs/delete/all")
    public ResponseEntity<Void> deleteAllOnlineReg(@Valid @RequestBody OnlineRegFilterVM onlineRegFilter) {
        log.debug("REST request to delete all selected online registrations");
        onlineRegService.deleteAll(onlineRegFilter);
        return ResponseEntity.ok()
            .headers(HeaderUtil.createAlert("pcsApp.backendOnlineReg.deletedAll", String.valueOf(onlineRegFilter.getOnlineRegIdList().size())))
            .build();
    }

    @SuppressWarnings({"MissingJavadocMethod", "MultipleStringLiterals"})
    @PostMapping(value = "/backend-online-regs/pdf/all", produces = "application/zip")
    public ResponseEntity<byte[]> getAllOnlineRegPdf(@RequestBody OnlineRegFilterVM onlineRegFilter) {
        List<OnlineRegistration> onlineRegs = onlineRegService.findAllByIds(onlineRegFilter.getOnlineRegIdList());
        String congressCode = !onlineRegs.isEmpty() ? onlineRegs.getFirst().getCongress().getMeetingCode().toLowerCase() : "";
        byte[] pdfBytes = onlineRegPdfService.getAllPdf(onlineRegs);

        HttpHeaders headers = new HttpHeaders();
        headers.add("Cache-Control", "no-cache, no-store, must-revalidate");
        headers.add("Pragma", "no-cache");
        headers.add("Expires", "0");
        String fileName = normalizeForFilename(congressCode + "all-online-reg") + ".pdf";
        headers.add("Content-Disposition", "inline; filename=" + fileName);

        return ResponseEntity
            .ok()
            .headers(headers)
            .contentLength(pdfBytes.length)
            .contentType(MediaType.parseMediaType("application/octet-stream"))
            .body(pdfBytes);
    }

    @SuppressWarnings({"MissingJavadocMethod", "MultipleStringLiterals", "IllegalCatch"})
    @PostMapping(value = "/backend-online-regs/attachments/all", produces = "application/zip")
    public ResponseEntity<byte[]> getAllOnlineRegAttachments(@RequestBody OnlineRegFilterVM onlineRegFilter) {
        List<OnlineRegistration> onlineRegs = onlineRegService.findAllByIds(onlineRegFilter.getOnlineRegIdList());
        String congressCode = !onlineRegs.isEmpty() ? onlineRegs.getFirst().getCongress().getMeetingCode().toLowerCase() : "";

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream(); ZipOutputStream zos = new ZipOutputStream(baos)) {
            Set<String> usedEntryNames = new HashSet<>();
            for (OnlineRegistration onlineReg : onlineRegs) {
                PcsFile pcsFile = pcsFileService.findAllByOnlineRegistrationId(onlineReg.getId()).stream().findFirst().orElse(null);
                if (pcsFile == null) {
                    continue;
                }
                zos.putNextEntry(new ZipEntry(buildAttachmentEntryName(onlineReg, pcsFile, usedEntryNames)));
                zos.write(pcsFile.getFile());
                zos.closeEntry();
            }
            zos.finish();

            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd-HH-mm-ss"));
            String fileNameBase = congressCode.isEmpty() ? "online-attachments" : normalizeForFilename(congressCode) + "-online-attachments";
            String fileName = fileNameBase + "-" + timestamp + ".zip";

            HttpHeaders headers = new HttpHeaders();
            headers.add("Cache-Control", "no-cache, no-store, must-revalidate");
            headers.add("Pragma", "no-cache");
            headers.add("Expires", "0");
            headers.add("Content-Disposition", "attachment; filename=" + fileName);

            byte[] zipBytes = baos.toByteArray();
            return ResponseEntity.ok().headers(headers).contentLength(zipBytes.length)
                .contentType(MediaType.parseMediaType("application/zip")).body(zipBytes);
        } catch (IOException e) {
            log.error("Error while creating online reg attachments zip", e);
            return ResponseEntity.internalServerError().build();
        }
    }

    private String buildAttachmentEntryName(OnlineRegistration onlineReg, PcsFile pcsFile, Set<String> usedEntryNames) {
        List<String> parts = new ArrayList<>();
        if (onlineReg.getLastName() != null && !onlineReg.getLastName().isBlank()) {
            parts.add(normalizeForFilename(onlineReg.getLastName()));
        }
        if (onlineReg.getFirstName() != null && !onlineReg.getFirstName().isBlank()) {
            parts.add(normalizeForFilename(onlineReg.getFirstName()));
        }
        parts.add("online-attachment");
        if (onlineReg.getCongress() != null && onlineReg.getCongress().getMeetingCode() != null && !onlineReg.getCongress().getMeetingCode().isBlank()) {
            parts.add(normalizeForFilename(onlineReg.getCongress().getMeetingCode()));
        }
        String baseName = String.join("-", parts);
        String extension = extractExtension(pcsFile.getName());

        String entryName = extension.isEmpty() ? baseName : baseName + "." + extension;
        int suffix = 2;
        while (!usedEntryNames.add(entryName)) {
            entryName = extension.isEmpty() ? baseName + "-" + suffix : baseName + "-" + suffix + "." + extension;
            suffix++;
        }
        return entryName;
    }

    private String extractExtension(String fileName) {
        int dotIndex = fileName == null ? -1 : fileName.lastIndexOf('.');
        return dotIndex < 0 ? "" : fileName.substring(dotIndex + 1).toLowerCase(Locale.ROOT);
    }

    @SuppressWarnings("MissingJavadocMethod")
    @GetMapping("/backend-online-regs/congress/{id}")
    public List<OnlineRegistrationDTO> getAllOnlineRegsById(@PathVariable Long id) {
        log.debug("REST request to get all online registrations by congress id: {}", id);
        return onlineRegService.findAllByCongressId(id);
    }

    @SuppressWarnings("MissingJavadocMethod")
    @GetMapping("/backend-online-regs/congress/{id}/page")
    public ResponseEntity<List<OnlineRegistrationDTO>> getPageByCongressId(@PathVariable Long id, @RequestParam(required = false) String keyword,
            @PageableDefault(size = 15, sort = "dateOfApp", direction = Sort.Direction.DESC) Pageable pageable) throws URISyntaxException {
        log.debug("REST request to get a page of online registrations by congress id: {}, keyword: {}", id, keyword);
        Page<OnlineRegistrationDTO> page = onlineRegService.findPageByCongressId(id, keyword, pageable);
        HttpHeaders headers = PaginationUtil.generatePaginationHttpHeaders(page, "/api/backend-online-regs/congress/" + id + "/page");
        return new ResponseEntity<>(page.getContent(), headers, HttpStatus.OK);
    }

    @SuppressWarnings("MissingJavadocMethod")
    @GetMapping("/backend-online-regs/congress/{id}/ids")
    public List<Long> getIdsByCongressId(@PathVariable Long id, @RequestParam(required = false) String keyword) {
        log.debug("REST request to get the ids of online registrations by congress id: {}, keyword: {}", id, keyword);
        return onlineRegService.findIdsByCongressId(id, keyword);
    }

    @SuppressWarnings("MissingJavadocMethod")
    @GetMapping("/backend-online-regs/{id}/custom-answers")
    public List<OnlineRegistrationCustomAnswer> getAllOnlineRegCustomAnswersByOnlineRegId(@PathVariable Long id) {
        log.debug("REST request to get all custom answers by registration id: {}", id);
        return orcaRepository.findAllByOnlineRegistrationIdOrderByQuestionQuestionOrderAsc(id);
    }

    @SuppressWarnings("MissingJavadocMethod")
    @GetMapping("/backend-online-regs/{id}")
    public ResponseEntity<OnlineRegistrationVM> getOnlineReg(@PathVariable Long id) {
        log.debug("REST request to get online registrations by id : {}", id);
        return onlineRegService.findById(id)
            .map(result -> {
                final OnlineRegistrationVM vm = onlineRegService.createVM(result);
                pcsFileService.findAllByOnlineRegistrationId(id).stream().findFirst().ifPresent(pcsFile -> {
                    vm.setAttachmentName(pcsFile.getName());
                    vm.setAttachmentContentType(pcsFile.getFileContentType());
                    vm.setAttachmentFile(pcsFile.getFile());
                });
                return new ResponseEntity<>(vm, HttpStatus.OK);
            })
            .orElse(new ResponseEntity<>(HttpStatus.NOT_FOUND));
    }

    @SuppressWarnings({"MissingJavadocMethod", "MultipleStringLiterals"})
    @GetMapping("/backend-online-regs/{id}/download")
    public ResponseEntity<byte[]> downloadAttachment(@PathVariable Long id) {
        log.debug("REST request to get GdqsFile : {}", id);
        OnlineRegistration onlineReg = onlineRegService.findById(id).orElse(null);
        if (onlineReg == null) {
            return ResponseEntity.notFound().build();
        }
        PcsFile pcsFile = pcsFileService.findAllByOnlineRegistrationId(id).stream().findFirst().orElse(null);
        if (pcsFile == null) {
            return ResponseEntity.notFound().build();
        }

        HttpHeaders headers = new HttpHeaders();
        headers.add("Cache-Control", "no-cache, no-store, must-revalidate");
        headers.add("Pragma", "no-cache");
        headers.add("Expires", "0");
        String fileName = buildAttachmentEntryName(onlineReg, pcsFile, new HashSet<>());

        headers.add("Content-Disposition", "attachment; filename=" + fileName);

        return ResponseEntity.ok().headers(headers).contentLength(pcsFile.getFile().length)
            .contentType(MediaType.parseMediaType(pcsFile.getFileContentType())).body(pcsFile.getFile());
    }

    @SuppressWarnings("MissingJavadocMethod")
    @DeleteMapping("/backend-online-regs/{id}")
    public ResponseEntity<Void> deleteOnlineReg(@PathVariable Long id) {
        log.debug("REST request to delete online registrations by id : {}", id);
        try {
            OnlineRegistration onlineRegistration = onlineRegService.getById(id);
            onlineRegService.delete(onlineRegistration.getId());
            orcaRepository.deleteAllByOnlineRegistrationId(onlineRegistration.getId());
            return ResponseEntity.ok().headers(HeaderUtil.createEntityDeletionAlert(ENTITY_NAME, id.toString())).build();
        } catch (DataIntegrityViolationException e) {
            log.debug("Constraint violation exception during delete operation.", e);
            return ResponseEntity.badRequest().headers(HeaderUtil.createDeleteConstraintViolationAlert("onlineReg", e)).body(null);
        }
    }
}
