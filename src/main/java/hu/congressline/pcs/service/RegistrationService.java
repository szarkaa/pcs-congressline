package hu.congressline.pcs.service;

import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.xssf.usermodel.XSSFCell;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFFont;
import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import hu.congressline.pcs.domain.BankAccount;
import hu.congressline.pcs.domain.ChargeableItem;
import hu.congressline.pcs.domain.Congress;
import hu.congressline.pcs.domain.Country;
import hu.congressline.pcs.domain.OrderedOptionalService;
import hu.congressline.pcs.domain.Registration;
import hu.congressline.pcs.domain.RegistrationRegistrationType;
import hu.congressline.pcs.domain.RoomReservationRegistration;
import hu.congressline.pcs.domain.Workplace;
import hu.congressline.pcs.domain.enumeration.RegistrationTypeType;
import hu.congressline.pcs.repository.AccPeopleRepository;
import hu.congressline.pcs.repository.CountryRepository;
import hu.congressline.pcs.repository.OnlineRegistrationCustomAnswerRepository;
import hu.congressline.pcs.repository.OrderedOptionalServiceRepository;
import hu.congressline.pcs.repository.RegistrationRegistrationTypeRepository;
import hu.congressline.pcs.repository.RegistrationRepository;
import hu.congressline.pcs.repository.RoomReservationRegistrationRepository;
import hu.congressline.pcs.service.dto.RegistrationSummaryDTO;
import hu.congressline.pcs.service.util.RegistrationUploadHeader;
import hu.congressline.pcs.web.rest.vm.PcsBatchUploadVm;
import hu.congressline.pcs.web.rest.vm.RegistrationVM;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
@Service
@Transactional
public class RegistrationService {

    private static final String PROPERTY_PRESENTER = "presenter";
    private static final String PROPERTY_ETIQUETTE = "etiquette";
    private static final String PROPERTY_CLOSED = "closed";
    private static final String PROPERTY_CANCELLED = "cancelled";
    private static final String PROPERTY_ON_SPOT = "onSpot";
    private static final String PROPERTY_NO_SHOW = "noShow";
    private static final Set<String> BULK_UPDATABLE_PROPERTIES = Set.of(
        PROPERTY_PRESENTER, PROPERTY_ETIQUETTE, PROPERTY_CLOSED, PROPERTY_CANCELLED, PROPERTY_ON_SPOT, PROPERTY_NO_SHOW);

    private final RegistrationRepository repository;
    private final RegistrationRegistrationTypeRepository rrtRepository;
    private final RoomReservationRegistrationRepository rrrRepository;
    private final OrderedOptionalServiceRepository oosRepository;
    private final AccPeopleRepository accPeopleRepository;
    private final OrderedOptionalServiceService oosService;
    private final ChargedServiceService chargedServiceService;
    private final RoomReservationService roomReservationService;
    private final CongressService congressService;
    private final CountryRepository countryRepository;
    private final WorkplaceService workplaceService;
    private final OnlineRegistrationCustomAnswerRepository orcaRepository;

    @SuppressWarnings("MissingJavadocMethod")
    public Registration save(Registration registration) {
        log.debug("Request to save registration : {}", registration);
        injectRegId(registration);
        if (registration.getDateOfApp() == null) {
            registration.setDateOfApp(LocalDate.now());
        }
        return repository.save(registration);
    }

    @SuppressWarnings("MissingJavadocMethod")
    public Registration save(@NonNull RegistrationVM viewModel) {
        log.debug("Request to save registration from view model: {}", viewModel);
        Registration registration = viewModel.getId() != null ? getById(viewModel.getId()) : new Registration();
        registration.update(viewModel);
        registration.setInvoiceCountry(viewModel.getInvoiceCountryId() != null ? countryRepository.findById(viewModel.getInvoiceCountryId()).orElse(null) : null);
        registration.setWorkplace(viewModel.getWorkplaceId() != null ? workplaceService.findById(viewModel.getWorkplaceId()).orElse(null) : null);
        registration.setCountry(viewModel.getCountryId() != null ? countryRepository.findById(viewModel.getCountryId()).orElse(null) : null);
        if (registration.getCongress() == null) {
            final Congress congress = congressService.getById(viewModel.getCongressId());
            registration.setCongress(congress);
        }
        return save(registration);
    }

    @SuppressWarnings("MissingJavadocMethod")
    @Transactional(readOnly = true)
    public List<Registration> findAllByCongressId(Long id) {
        log.debug("Request to get all registrations by congress id: {}", id);
        return repository.findAllByCongressId(id);
    }

    @SuppressWarnings("MissingJavadocMethod")
    @Transactional(readOnly = true)
    public List<Registration> findAllByCongressIdAndIds(Long congressId, Set<Long> ids) {
        log.debug("Request to get all registrations by congress congress id: {} and ids: {}", congressId, ids);
        return repository.findAllByCongressIdAndIdIn(congressId, ids);
    }

    @SuppressWarnings("MissingJavadocMethod")
    @Transactional
    public int bulkUpdateProperty(Long congressId, Set<Long> ids, String property, Boolean value) {
        log.debug("Request to bulk update property {} to {} for registrations {} of congress {}", property, value, ids, congressId);
        if (!BULK_UPDATABLE_PROPERTIES.contains(property)) {
            throw new IllegalArgumentException("Property not allowed for bulk update: " + property);
        }
        final List<Registration> registrations = findAllByCongressIdAndIds(congressId, ids);
        registrations.forEach(registration -> setBulkUpdatableProperty(registration, property, value));
        repository.saveAll(registrations);
        return registrations.size();
    }

    private void setBulkUpdatableProperty(Registration registration, String property, Boolean value) {
        switch (property) {
            case PROPERTY_PRESENTER -> registration.setPresenter(value);
            case PROPERTY_ETIQUETTE -> registration.setEtiquette(value);
            case PROPERTY_CLOSED -> registration.setClosed(value);
            case PROPERTY_CANCELLED -> registration.setCancelled(value);
            case PROPERTY_ON_SPOT -> registration.setOnSpot(value);
            case PROPERTY_NO_SHOW -> registration.setNoShow(value);
            default -> throw new IllegalArgumentException("Unknown property: " + property);
        }
    }

    @SuppressWarnings("MissingJavadocMethod")
    @Transactional
    public Optional<Registration> findTheFirstOneByCongressId(Long id) {
        return repository.findFirstRegistrationByCongressId(id);
    }

    @SuppressWarnings("MissingJavadocMethod")
    @Transactional(readOnly = true)
    public Optional<Registration> findById(Long id) {
        log.debug("Request to find registration by id: {}", id);
        return id != null ? repository.findById(id) : Optional.empty();
    }

    @SuppressWarnings("MissingJavadocMethod")
    @Transactional(readOnly = true)
    public Registration getById(Long id) {
        log.debug("Request to get registration by id: {}", id);
        return repository.findById(id).orElseThrow(() -> new IllegalArgumentException("Registration not found by id: " + id));
    }

    @SuppressWarnings("MissingJavadocMethod")
    @Transactional(readOnly = true)
    public Long findNextIdAfterDeletedId(Long id, Long congressId) {
        Long nextId = null;
        List<Long> list = repository.findNextIdAfterDeletedId(id, congressId);
        if (list.isEmpty()) {
            list = repository.findPreviousIdAfterDeletedId(id, congressId);
            if (!list.isEmpty()) {
                nextId = list.getFirst();
            }
        } else {
            nextId = list.getFirst();
        }
        return nextId;
    }

    @SuppressWarnings("MissingJavadocMethod")
    @Transactional(readOnly = true)
    public RegistrationSummaryDTO getRegistrationSummaryByCongressId(Long id) {
        RegistrationSummaryDTO dto = new RegistrationSummaryDTO();
        dto.setRegistered(repository.countByCongressId(id));
        dto.setOnSpot(repository.countByCongressIdAndOnSpot(id, Boolean.TRUE));
        dto.setAccPeople(repository.countAccPeopleByCongressId(id, RegistrationTypeType.ACCOMPANYING_FEE));
        return dto;
    }

    @SuppressWarnings("MissingJavadocMethod")
    @Transactional(readOnly = true)
    public String getRegistrationCurrency(Registration registration) {
        final List<RegistrationRegistrationType> rrtList = rrtRepository.findAllByRegistrationId(registration.getId());
        final List<RoomReservationRegistration> rrrList = rrrRepository.findAllByRegistrationId(registration.getId());
        final List<OrderedOptionalService> oosList = oosRepository.findAllByRegistrationId(registration.getId());

        return getCurrency(rrtList, rrrList, oosList);
    }

    @SuppressWarnings("MissingJavadocMethod")
    public void delete(Long id) {
        log.debug("Request to delete Registration : {}", id);
        orcaRepository.deleteAllByRegistrationId(id);
        chargedServiceService.deleteAllByRegistrationId(id);
        accPeopleRepository.deleteAllByRegistrationRegistrationTypeRegistrationId(id);
        rrtRepository.deleteAllByRegistrationId(id);
        roomReservationService.deleteAllByRegistrationId(id);
        oosService.deleteAllByRegistrationId(id);
        workplaceService.deleteByRegistrationId(id);
        repository.deleteById(id);
    }

    /**
     * Blank registration upload file: a single sheet whose first row holds every column header
     * {@link #processUploadedRegistrations(PcsBatchUploadVm)} accepts, in {@link RegistrationUploadHeader} order.
     * Built from the enum, so the template always matches what the upload parser expects.
     */
    @Transactional(readOnly = true)
    public byte[] createUploadTemplateXlsx() throws IOException {
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            final XSSFSheet sheet = workbook.createSheet("registrations");
            final XSSFFont boldFont = workbook.createFont();
            boldFont.setBold(true);
            final XSSFCellStyle headerStyle = workbook.createCellStyle();
            headerStyle.setFont(boldFont);

            final XSSFRow headerRow = sheet.createRow(0);
            final RegistrationUploadHeader[] headers = RegistrationUploadHeader.values();
            for (int colIdx = 0; colIdx < headers.length; colIdx++) {
                final XSSFCell cell = headerRow.createCell(colIdx);
                cell.setCellValue(headers[colIdx].getHeaderName());
                cell.setCellStyle(headerStyle);
                sheet.autoSizeColumn(colIdx);
            }
            sheet.createFreezePane(0, 1);

            workbook.write(out);
            return out.toByteArray();
        }
    }

    @SuppressWarnings("MissingJavadocMethod")
    public List<String> processUploadedRegistrations(PcsBatchUploadVm pcsFile) {
        log.debug("Process uploaded registrations");
        List<String> messageList = new ArrayList<>();
        Congress congress = congressService.getById(pcsFile.getCongressId());
        try {
            final XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(pcsFile.getFile()));
            final XSSFSheet sheet = workbook.getSheetAt(0);

            final Map<RegistrationUploadHeader, Integer> headerNameIndexMap = collectBatchUploadHeaderNames(sheet.getRow(0), messageList);
            if (!messageList.isEmpty()) {
                String message = "First row must be header row with the following possible headers: title, family_name, first_name, position, "
                        + "other_data, department, country, zip_code, city, street, phone, email, invoice_name,"
                        + "invoice_country, invoice_zip_code, invoice_city, invoice_address, invoice_tax_number,"
                        + "workplace_name, workplace_vat_reg_number, workplace_department, workplace_zip_code, workplace_city,"
                        + "workplace_street, workplace_phone, workplace_email, workplace_country";
                messageList.add(message);
                return messageList;
            }

            for (int rowIdx = 1; rowIdx <= sheet.getLastRowNum(); rowIdx++) {
                final XSSFRow row = sheet.getRow(rowIdx);
                validateBatchUploadRow(row, rowIdx, headerNameIndexMap, messageList);
            }

            if (messageList.isEmpty()) {
                List<Registration> list = new ArrayList<>();
                for (int rowIdx = 1; rowIdx <= sheet.getLastRowNum(); rowIdx++) {
                    final XSSFRow row = sheet.getRow(rowIdx);
                    if (!isRowEmpty(row)) {
                        list.add(createRegistrationFromBatchUploadRow(congress, row, headerNameIndexMap));
                    }
                }

                list.forEach(registration -> {
                    final Registration result = save(registration);
                    messageList.add(result.getLastName() + ", " + result.getFirstName() + " successfully saved with reg id: " + result.getRegId());
                });
            }

        } catch (IOException e) {
            log.error("Failed to create xlsx workbook from uploaded bytestream", e);
            messageList.add("Failed to create xlsx registrations from the uploaded file.");
        }
        return messageList;
    }

    @SafeVarargs
    private String getCurrency(List<? extends ChargeableItem>... items) {
        String currency = null;
        for (List<? extends ChargeableItem> itemList : items) {
            for (ChargeableItem item : itemList) {
                currency = item.getChargeableItemCurrency();
                break;
            }

            if (currency != null) {
                break;
            }
        }
        return currency;
    }

    private Registration createRegistrationFromBatchUploadRow(Congress congress, XSSFRow row, Map<RegistrationUploadHeader, Integer> headerNameIndexMap) {
        Registration registration = new Registration();
        registration.setCongress(congress);
        DataFormatter formatter = new DataFormatter();
        Optional.ofNullable(headerNameIndexMap.get(RegistrationUploadHeader.REG_UPLOAD_TITLE))
                .flatMap(idx -> Optional.ofNullable(row.getCell(idx))).ifPresent(cell -> registration.setTitle(formatter.formatCellValue(cell)));
        Optional.ofNullable(headerNameIndexMap.get(RegistrationUploadHeader.REG_UPLOAD_FAMILY_NAME))
                .flatMap(idx -> Optional.ofNullable(row.getCell(idx))).ifPresent(cell -> registration.setLastName(formatter.formatCellValue(cell)));
        Optional.ofNullable(headerNameIndexMap.get(RegistrationUploadHeader.REG_UPLOAD_FIRST_NAME))
                .flatMap(idx -> Optional.ofNullable(row.getCell(idx))).ifPresent(cell -> registration.setFirstName(formatter.formatCellValue(cell)));
        Optional.ofNullable(headerNameIndexMap.get(RegistrationUploadHeader.REG_UPLOAD_POSITION))
                .flatMap(idx -> Optional.ofNullable(row.getCell(idx))).ifPresent(cell -> registration.setPosition(formatter.formatCellValue(cell)));
        Optional.ofNullable(headerNameIndexMap.get(RegistrationUploadHeader.REG_UPLOAD_OTHER_DATA))
                .flatMap(idx -> Optional.ofNullable(row.getCell(idx))).ifPresent(cell -> registration.setOtherData(formatter.formatCellValue(cell)));
        Optional.ofNullable(headerNameIndexMap.get(RegistrationUploadHeader.REG_UPLOAD_DEPARTMENT))
                .flatMap(idx -> Optional.ofNullable(row.getCell(idx))).ifPresent(cell -> registration.setDepartment(formatter.formatCellValue(cell)));
        Optional.ofNullable(headerNameIndexMap.get(RegistrationUploadHeader.REG_UPLOAD_COUNTRY))
                .flatMap(idx -> Optional.ofNullable(row.getCell(idx))).ifPresent(cell -> registration.setCountry(getCountryFromCellValue(cell)));
        Optional.ofNullable(headerNameIndexMap.get(RegistrationUploadHeader.REG_UPLOAD_ZIP_CODE))
                .flatMap(idx -> Optional.ofNullable(row.getCell(idx))).ifPresent(cell -> registration.setZipCode(formatter.formatCellValue(cell)));
        Optional.ofNullable(headerNameIndexMap.get(RegistrationUploadHeader.REG_UPLOAD_CITY))
                .flatMap(idx -> Optional.ofNullable(row.getCell(idx))).ifPresent(cell -> registration.setCity(formatter.formatCellValue(cell)));
        Optional.ofNullable(headerNameIndexMap.get(RegistrationUploadHeader.REG_UPLOAD_STREET))
                .flatMap(idx -> Optional.ofNullable(row.getCell(idx))).ifPresent(cell -> registration.setStreet(formatter.formatCellValue(cell)));
        Optional.ofNullable(headerNameIndexMap.get(RegistrationUploadHeader.REG_UPLOAD_PHONE))
                .flatMap(idx -> Optional.ofNullable(row.getCell(idx))).ifPresent(cell -> registration.setPhone(formatter.formatCellValue(cell)));
        Optional.ofNullable(headerNameIndexMap.get(RegistrationUploadHeader.REG_UPLOAD_EMAIL))
                .flatMap(idx -> Optional.ofNullable(row.getCell(idx))).ifPresent(cell -> registration.setEmail(formatter.formatCellValue(cell)));
        Optional.ofNullable(headerNameIndexMap.get(RegistrationUploadHeader.REG_UPLOAD_INVOICE_NAME))
                .flatMap(idx -> Optional.ofNullable(row.getCell(idx))).ifPresent(cell -> registration.setInvoiceName(formatter.formatCellValue(cell)));
        Optional.ofNullable(headerNameIndexMap.get(RegistrationUploadHeader.REG_UPLOAD_INVOICE_COUNTRY))
                .flatMap(idx -> Optional.ofNullable(row.getCell(idx))).ifPresent(cell -> registration.setInvoiceCountry(getCountryFromCellValue(cell)));
        Optional.ofNullable(headerNameIndexMap.get(RegistrationUploadHeader.REG_UPLOAD_INVOICE_ZIP_CODE))
                .flatMap(idx -> Optional.ofNullable(row.getCell(idx))).ifPresent(cell -> registration.setInvoiceZipCode(formatter.formatCellValue(cell)));
        Optional.ofNullable(headerNameIndexMap.get(RegistrationUploadHeader.REG_UPLOAD_INVOICE_CITY))
                .flatMap(idx -> Optional.ofNullable(row.getCell(idx))).ifPresent(cell -> registration.setInvoiceCity(formatter.formatCellValue(cell)));
        Optional.ofNullable(headerNameIndexMap.get(RegistrationUploadHeader.REG_UPLOAD_INVOICE_ADDRESS))
                .flatMap(idx -> Optional.ofNullable(row.getCell(idx))).ifPresent(cell -> registration.setInvoiceAddress(formatter.formatCellValue(cell)));
        Optional.ofNullable(headerNameIndexMap.get(RegistrationUploadHeader.REG_UPLOAD_INVOICE_TAX_NUMBER))
                .flatMap(idx -> Optional.ofNullable(row.getCell(idx))).ifPresent(cell -> registration.setInvoiceTaxNumber(formatter.formatCellValue(cell)));

        registration.setWorkplace(getWorkplaceFromCellValue(congress, row, headerNameIndexMap));
        return registration;
    }

    private Workplace getWorkplaceFromCellValue(Congress congress, XSSFRow row, Map<RegistrationUploadHeader, Integer> headerNameIndexMap) {
        DataFormatter formatter = new DataFormatter();
        String workplaceName = Optional.ofNullable(headerNameIndexMap.get(RegistrationUploadHeader.REG_UPLOAD_WORKPLACE_NAME))
            .flatMap(idx -> Optional.ofNullable(row.getCell(idx))).map(formatter::formatCellValue).orElse(null);
        if (!StringUtils.hasText(workplaceName)) {
            return null;
        }

        Workplace workplace = new Workplace();
        workplace.setCongress(congress);
        Optional.ofNullable(headerNameIndexMap.get(RegistrationUploadHeader.REG_UPLOAD_WORKPLACE_NAME))
                .flatMap(idx -> Optional.ofNullable(row.getCell(idx))).ifPresent(cell -> workplace.setName(formatter.formatCellValue(cell)));
        Optional.ofNullable(headerNameIndexMap.get(RegistrationUploadHeader.REG_UPLOAD_WORKPLACE_VAT_REG_NUMBER))
                .flatMap(idx -> Optional.ofNullable(row.getCell(idx))).ifPresent(cell -> workplace.setVatRegNumber(formatter.formatCellValue(cell)));
        Optional.ofNullable(headerNameIndexMap.get(RegistrationUploadHeader.REG_UPLOAD_WORKPLACE_COUNTRY))
                .flatMap(idx -> Optional.ofNullable(row.getCell(idx))).ifPresent(cell -> workplace.setCountry(getCountryFromCellValue(cell)));
        Optional.ofNullable(headerNameIndexMap.get(RegistrationUploadHeader.REG_UPLOAD_WORKPLACE_DEPARTMENT))
                .flatMap(idx -> Optional.ofNullable(row.getCell(idx))).ifPresent(cell -> workplace.setDepartment(formatter.formatCellValue(cell)));
        Optional.ofNullable(headerNameIndexMap.get(RegistrationUploadHeader.REG_UPLOAD_WORKPLACE_ZIP_CODE))
                .flatMap(idx -> Optional.ofNullable(row.getCell(idx))).ifPresent(cell -> workplace.setZipCode(formatter.formatCellValue(cell)));
        Optional.ofNullable(headerNameIndexMap.get(RegistrationUploadHeader.REG_UPLOAD_WORKPLACE_CITY))
                .flatMap(idx -> Optional.ofNullable(row.getCell(idx))).ifPresent(cell -> workplace.setCity(formatter.formatCellValue(cell)));
        Optional.ofNullable(headerNameIndexMap.get(RegistrationUploadHeader.REG_UPLOAD_WORKPLACE_STREET))
                .flatMap(idx -> Optional.ofNullable(row.getCell(idx))).ifPresent(cell -> workplace.setStreet(formatter.formatCellValue(cell)));
        Optional.ofNullable(headerNameIndexMap.get(RegistrationUploadHeader.REG_UPLOAD_WORKPLACE_PHONE))
                .flatMap(idx -> Optional.ofNullable(row.getCell(idx))).ifPresent(cell -> workplace.setPhone(formatter.formatCellValue(cell)));
        Optional.ofNullable(headerNameIndexMap.get(RegistrationUploadHeader.REG_UPLOAD_WORKPLACE_EMAIL))
                .flatMap(idx -> Optional.ofNullable(row.getCell(idx))).ifPresent(cell -> workplace.setEmail(formatter.formatCellValue(cell)));
        return workplaceService.save(workplace);
    }

    private Country getCountryFromCellValue(XSSFCell cell) {
        DataFormatter formatter = new DataFormatter();
        if (cell == null || formatter.formatCellValue(cell).isEmpty()) {
            return null;
        }
        return countryRepository.findOneByName(formatter.formatCellValue(cell)).orElse(null);
    }

    private boolean isRowEmpty(XSSFRow row) {
        if (row == null) {
            return true;
        }

        DataFormatter formatter = new DataFormatter();

        for (int colIdx = 0; colIdx < Math.min(RegistrationUploadHeader.values().length, row.getLastCellNum()); colIdx++) {
            XSSFCell cell = row.getCell(colIdx);
            if (cell == null) {
                continue;
            }

            String value = formatter.formatCellValue(cell);

            if (value != null && !value.trim().isEmpty()) {
                return false; // found non-empty cell
            }
        }

        return true; // all cells empty
    }

    private void validateBatchUploadRow(XSSFRow row, int rowIdx, Map<RegistrationUploadHeader, Integer> headerNameIndexMap, List<String> messageList) {
        if (isRowEmpty(row)) {
            return;
        }

        int xlsRowIdx = rowIdx + 1;
        int cellIdx = Optional.ofNullable(headerNameIndexMap.get(RegistrationUploadHeader.REG_UPLOAD_FAMILY_NAME)).orElse(Integer.MAX_VALUE);

        XSSFCell cell = row.getCell(cellIdx);
        if (cell == null || cell.getStringCellValue().isEmpty()) {
            messageList.add(xlsRowIdx + ". row: Family name can not be empty.");
        }

        cellIdx = Optional.ofNullable(headerNameIndexMap.get(RegistrationUploadHeader.REG_UPLOAD_FIRST_NAME)).orElse(Integer.MAX_VALUE);
        cell = row.getCell(cellIdx);
        if (cell == null || cell.getStringCellValue().isEmpty()) {
            messageList.add(xlsRowIdx + ". row: First name can not be empty.");
        }

        cellIdx = Optional.ofNullable(headerNameIndexMap.get(RegistrationUploadHeader.REG_UPLOAD_COUNTRY)).orElse(Integer.MAX_VALUE);
        cell = row.getCell(cellIdx);
        if (cell != null && !cell.getStringCellValue().isEmpty()) {
            if (countryRepository.findOneByName(cell.getStringCellValue()).isEmpty()) {
                messageList.add(xlsRowIdx + ". row: Country name does not exist in the pcs system.");
            }
        }

        cellIdx = Optional.ofNullable(headerNameIndexMap.get(RegistrationUploadHeader.REG_UPLOAD_INVOICE_COUNTRY)).orElse(Integer.MAX_VALUE);
        cell = row.getCell(cellIdx);
        if (cell != null && !cell.getStringCellValue().isEmpty()) {
            if (countryRepository.findOneByName(cell.getStringCellValue()).isEmpty()) {
                messageList.add(xlsRowIdx + ". row: Invoice country name does not exist in the pcs system.");
            }
        }

        cellIdx = Optional.ofNullable(headerNameIndexMap.get(RegistrationUploadHeader.REG_UPLOAD_WORKPLACE_COUNTRY)).orElse(Integer.MAX_VALUE);
        cell = row.getCell(cellIdx);
        if (cell != null && !cell.getStringCellValue().isEmpty()) {
            if (countryRepository.findOneByName(cell.getStringCellValue()).isEmpty()) {
                messageList.add(xlsRowIdx + ". row: Workplace country name does not exist in the pcs system.");
            }
        }
    }

    private Map<RegistrationUploadHeader, Integer> collectBatchUploadHeaderNames(XSSFRow row, List<String> messageList) {
        Map<RegistrationUploadHeader, Integer> headerNameIndexMap = new HashMap<>();
        for (int colIdx = 0; colIdx < row.getLastCellNum(); colIdx++) {
            final String headerName = row.getCell(colIdx).getStringCellValue();
            final Optional<RegistrationUploadHeader> headerOpt = RegistrationUploadHeader.getHeaderByName(headerName);
            if (headerOpt.isPresent()) {
                headerNameIndexMap.put(headerOpt.get(), colIdx);
            } else {
                messageList.add(headerName + " is not a valid header name!");
            }
        }

        if (headerNameIndexMap.get(RegistrationUploadHeader.REG_UPLOAD_WORKPLACE_NAME) == null && (
                headerNameIndexMap.get(RegistrationUploadHeader.REG_UPLOAD_WORKPLACE_VAT_REG_NUMBER) != null
                    || headerNameIndexMap.get(RegistrationUploadHeader.REG_UPLOAD_WORKPLACE_DEPARTMENT) != null
                    || headerNameIndexMap.get(RegistrationUploadHeader.REG_UPLOAD_WORKPLACE_COUNTRY) != null
                    || headerNameIndexMap.get(RegistrationUploadHeader.REG_UPLOAD_WORKPLACE_ZIP_CODE) != null
                    || headerNameIndexMap.get(RegistrationUploadHeader.REG_UPLOAD_WORKPLACE_CITY) != null
                    || headerNameIndexMap.get(RegistrationUploadHeader.REG_UPLOAD_WORKPLACE_STREET) != null
                    || headerNameIndexMap.get(RegistrationUploadHeader.REG_UPLOAD_WORKPLACE_PHONE) != null
                    || headerNameIndexMap.get(RegistrationUploadHeader.REG_UPLOAD_WORKPLACE_EMAIL) != null
            )) {
            messageList.add("workplace_name must be in the column headers if any other workplace related column headers is in the header row!");
        }
        return headerNameIndexMap;
    }

    @SuppressWarnings("MissingJavadocMethod")
    @Transactional(readOnly = true)
    public Set<BankAccount> findBankAccountsByCongressAndCurrency(Long congressId, String currencyName) {
        Congress congress = congressService.getEagerById(congressId);
        final Set<BankAccount> bankAccounts = congress.getBankAccounts();
        return bankAccounts.stream().filter(account -> account.getCurrency().getCurrency().equals(currencyName)).collect(Collectors.toSet());
    }

    private void injectRegId(Registration registration) {
        if (registration.getRegId() == null) {
            Integer regId = repository.findLastRegistrationId(registration.getCongress().getId());
            registration.setRegId(regId == null ? Integer.valueOf(1) : Integer.valueOf(regId + 1));
        }
    }
}
