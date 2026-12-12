package hu.congressline.pcs.web.rest;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.util.Base64;
import java.util.List;

import hu.congressline.pcs.service.CreditCardReportService;
import hu.congressline.pcs.service.dto.CreditCardReportDTO;
import hu.congressline.pcs.web.rest.vm.CreditCardReportVM;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("/api")
public class CreditCardReportResource {

    // card payments listed when the report is opened or searched without any criteria
    private static final int LATEST_PAYMENT_COUNT = 20;

    private final CreditCardReportService service;

    @SuppressWarnings("MissingJavadocMethod")
    @GetMapping("/credit-card-report")
    public List<CreditCardReportDTO> get(@RequestParam String query) throws IOException {
        log.debug("REST request to get all CreditCardReportDTO");
        return findReportDtos(parseFilter(query));
    }

    @SuppressWarnings("MissingJavadocMethod")
    @GetMapping("/credit-card-report/download-report")
    public ResponseEntity<byte[]> download(@RequestParam String query) throws IOException {
        log.debug("REST request to download CreditCardReport");
        byte[] reportXlsx = new byte[0];
        final List<CreditCardReportDTO> dtos = findReportDtos(parseFilter(query));
        if (dtos.isEmpty()) {
            return new ResponseEntity<>((byte[]) null, HttpStatus.NOT_FOUND);
        } else {
            try {
                reportXlsx = service.downloadReportXls(dtos);
                HttpHeaders headers = new HttpHeaders();
                headers.setContentType(new MediaType("application", "vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
                String filename = "credit-card-report.xlsx";
                headers.add("Content-Disposition", String.format("attachment; filename=\"%s\"", filename));
                return new ResponseEntity<>(reportXlsx, headers, HttpStatus.OK);
            } catch (IOException e) {
                log.error("An error occurred while creating general report XLSX", e);
                return new ResponseEntity<>(reportXlsx, HttpStatus.INTERNAL_SERVER_ERROR);
            }
        }
    }

    private CreditCardReportVM parseFilter(String query) throws IOException {
        final ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        return mapper.readValue(new String(Base64.getDecoder().decode(query)), CreditCardReportVM.class);
    }

    // the report's rows: every card payment matching the criteria, or, when none is given, only the latest ones;
    // the list and the xls download both use it, so the download always holds what the table shows
    private List<CreditCardReportDTO> findReportDtos(CreditCardReportVM reportFilter) {
        if (CreditCardReportService.hasNoCriteria(reportFilter)) {
            return service.findLatest(LATEST_PAYMENT_COUNT);
        }
        return service.findAll(reportFilter);
    }
}
