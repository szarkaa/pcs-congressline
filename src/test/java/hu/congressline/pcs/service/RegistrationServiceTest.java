package hu.congressline.pcs.service;

import org.apache.poi.xssf.usermodel.XSSFRow;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import hu.congressline.pcs.domain.Congress;
import hu.congressline.pcs.domain.Country;
import hu.congressline.pcs.domain.OrderedOptionalService;
import hu.congressline.pcs.domain.Registration;
import hu.congressline.pcs.domain.RegistrationRegistrationType;
import hu.congressline.pcs.domain.RoomReservationRegistration;
import hu.congressline.pcs.repository.AccPeopleRepository;
import hu.congressline.pcs.repository.CountryRepository;
import hu.congressline.pcs.repository.OnlineRegistrationCustomAnswerRepository;
import hu.congressline.pcs.repository.OrderedOptionalServiceRepository;
import hu.congressline.pcs.repository.RegistrationRegistrationTypeRepository;
import hu.congressline.pcs.repository.RegistrationRepository;
import hu.congressline.pcs.repository.RoomReservationRegistrationRepository;
import hu.congressline.pcs.web.rest.vm.PcsBatchUploadVm;
import hu.congressline.pcs.web.rest.vm.RegistrationVM;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RegistrationServiceTest {

    private static final String FAMILY_NAME = "family_name";
    private static final String FIRST_NAME = "first_name";
    private static final String DOE = "Doe";
    private static final String JANE = "Jane";
    private static final String EUR = "EUR";
    private static final String HUF = "HUF";
    private static final String USD = "USD";
    private static final String NOT_A_REAL_HEADER = "not_a_real_header";
    private static final String NOWHERELAND = "Nowhereland";

    @Mock
    private RegistrationRepository repository;
    @Mock
    private RegistrationRegistrationTypeRepository rrtRepository;
    @Mock
    private RoomReservationRegistrationRepository rrrRepository;
    @Mock
    private OrderedOptionalServiceRepository oosRepository;
    @Mock
    private AccPeopleRepository accPeopleRepository;
    @Mock
    private OrderedOptionalServiceService oosService;
    @Mock
    private ChargedServiceService chargedServiceService;
    @Mock
    private RoomReservationService roomReservationService;
    @Mock
    private CongressService congressService;
    @Mock
    private CountryRepository countryRepository;
    @Mock
    private WorkplaceService workplaceService;
    @Mock
    private OnlineRegistrationCustomAnswerRepository orcaRepository;

    @InjectMocks
    private RegistrationService registrationService;

    private Congress congress;

    @BeforeEach
    void setUp() {
        congress = new Congress();
        congress.setId(1L);
    }

    @Test
    void save_whenNewRegistrationWithoutRegId_injectsFirstRegId() {
        Registration registration = new Registration();
        registration.setCongress(congress);
        when(repository.findLastRegistrationId(congress.getId())).thenReturn(null);
        when(repository.save(any(Registration.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Registration result = registrationService.save(registration);

        assertThat(result.getRegId()).isEqualTo(1);
    }

    @Test
    void save_whenNewRegistrationAndLastRegIdExists_injectsNextRegId() {
        Registration registration = new Registration();
        registration.setCongress(congress);
        when(repository.findLastRegistrationId(congress.getId())).thenReturn(5);
        when(repository.save(any(Registration.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Registration result = registrationService.save(registration);

        assertThat(result.getRegId()).isEqualTo(6);
    }

    @Test
    void save_whenRegIdAlreadySet_doesNotLookUpNextRegId() {
        Registration registration = new Registration();
        registration.setCongress(congress);
        registration.setRegId(42);
        when(repository.save(any(Registration.class))).thenAnswer(invocation -> invocation.getArgument(0));

        registrationService.save(registration);

        verify(repository, never()).findLastRegistrationId(anyLong());
    }

    @Test
    void save_whenDateOfAppMissing_defaultsToToday() {
        Registration registration = new Registration();
        registration.setCongress(congress);
        registration.setRegId(1);
        when(repository.save(any(Registration.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Registration result = registrationService.save(registration);

        assertThat(result.getDateOfApp()).isEqualTo(LocalDate.now());
    }

    @Test
    void save_whenDateOfAppPresent_keepsItUnchanged() {
        LocalDate explicitDate = LocalDate.of(2020, 1, 1);
        Registration registration = new Registration();
        registration.setCongress(congress);
        registration.setRegId(1);
        registration.setDateOfApp(explicitDate);
        when(repository.save(any(Registration.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Registration result = registrationService.save(registration);

        assertThat(result.getDateOfApp()).isEqualTo(explicitDate);
    }

    @Test
    void save_fromViewModel_whenNew_resolvesCountryWorkplaceAndCongress() {
        RegistrationVM viewModel = new RegistrationVM();
        viewModel.setLastName(DOE);
        viewModel.setFirstName(JANE);
        viewModel.setCongressId(congress.getId());
        viewModel.setCountryId(10L);

        Country country = new Country();
        country.setId(10L);
        when(countryRepository.findById(10L)).thenReturn(Optional.of(country));
        when(congressService.getById(congress.getId())).thenReturn(congress);
        when(repository.save(any(Registration.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Registration result = registrationService.save(viewModel);

        assertThat(result.getCountry()).isEqualTo(country);
        assertThat(result.getCongress()).isEqualTo(congress);
        assertThat(result.getLastName()).isEqualTo(DOE);
    }

    @Test
    void save_fromViewModel_whenUpdatingExisting_doesNotOverwriteCongress() {
        Registration existing = new Registration();
        existing.setId(99L);
        existing.setCongress(congress);
        existing.setRegId(3);
        when(repository.findById(99L)).thenReturn(Optional.of(existing));
        when(repository.save(any(Registration.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RegistrationVM viewModel = new RegistrationVM();
        viewModel.setId(99L);
        viewModel.setLastName(DOE);
        viewModel.setFirstName(JANE);
        viewModel.setCongressId(congress.getId());

        registrationService.save(viewModel);

        verify(congressService, never()).getById(anyLong());
    }

    @Test
    void getById_whenFound_returnsRegistration() {
        Registration registration = new Registration();
        registration.setId(1L);
        when(repository.findById(1L)).thenReturn(Optional.of(registration));

        assertThat(registrationService.getById(1L)).isEqualTo(registration);
    }

    @Test
    void getById_whenNotFound_throwsIllegalArgumentException() {
        when(repository.findById(404L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> registrationService.getById(404L));
    }

    @Test
    void findNextIdAfterDeletedId_whenNextIdExists_returnsIt() {
        when(repository.findNextIdAfterDeletedId(5L, 1L)).thenReturn(List.of(6L, 7L));

        Long nextId = registrationService.findNextIdAfterDeletedId(5L, 1L);

        assertThat(nextId).isEqualTo(6L);
    }

    @Test
    void findNextIdAfterDeletedId_whenNoNextId_fallsBackToPreviousId() {
        when(repository.findNextIdAfterDeletedId(5L, 1L)).thenReturn(List.of());
        when(repository.findPreviousIdAfterDeletedId(5L, 1L)).thenReturn(List.of(4L, 3L));

        Long nextId = registrationService.findNextIdAfterDeletedId(5L, 1L);

        assertThat(nextId).isEqualTo(4L);
    }

    @Test
    void findNextIdAfterDeletedId_whenNeitherExists_returnsNull() {
        when(repository.findNextIdAfterDeletedId(5L, 1L)).thenReturn(List.of());
        when(repository.findPreviousIdAfterDeletedId(5L, 1L)).thenReturn(List.of());

        assertThat(registrationService.findNextIdAfterDeletedId(5L, 1L)).isNull();
    }

    @Test
    void getRegistrationCurrency_prefersRegistrationTypeCurrency() {
        Registration registration = new Registration();
        registration.setId(1L);

        RegistrationRegistrationType rrt = mock(RegistrationRegistrationType.class);
        when(rrt.getChargeableItemCurrency()).thenReturn(EUR);
        when(rrtRepository.findAllByRegistrationId(1L)).thenReturn(List.of(rrt));
        when(rrrRepository.findAllByRegistrationId(1L)).thenReturn(List.of());
        when(oosRepository.findAllByRegistrationId(1L)).thenReturn(List.of());

        assertThat(registrationService.getRegistrationCurrency(registration)).isEqualTo(EUR);
    }

    @Test
    void getRegistrationCurrency_fallsBackToRoomReservationCurrency() {
        Registration registration = new Registration();
        registration.setId(1L);

        RoomReservationRegistration rrr = mock(RoomReservationRegistration.class);
        when(rrr.getChargeableItemCurrency()).thenReturn(HUF);
        when(rrtRepository.findAllByRegistrationId(1L)).thenReturn(List.of());
        when(rrrRepository.findAllByRegistrationId(1L)).thenReturn(List.of(rrr));
        when(oosRepository.findAllByRegistrationId(1L)).thenReturn(List.of());

        assertThat(registrationService.getRegistrationCurrency(registration)).isEqualTo(HUF);
    }

    @Test
    void getRegistrationCurrency_fallsBackToOptionalServiceCurrency() {
        Registration registration = new Registration();
        registration.setId(1L);

        OrderedOptionalService oos = mock(OrderedOptionalService.class);
        when(oos.getChargeableItemCurrency()).thenReturn(USD);
        when(rrtRepository.findAllByRegistrationId(1L)).thenReturn(List.of());
        when(rrrRepository.findAllByRegistrationId(1L)).thenReturn(List.of());
        when(oosRepository.findAllByRegistrationId(1L)).thenReturn(List.of(oos));

        assertThat(registrationService.getRegistrationCurrency(registration)).isEqualTo(USD);
    }

    @Test
    void getRegistrationCurrency_whenNoChargeableItems_returnsNull() {
        Registration registration = new Registration();
        registration.setId(1L);
        when(rrtRepository.findAllByRegistrationId(1L)).thenReturn(List.of());
        when(rrrRepository.findAllByRegistrationId(1L)).thenReturn(List.of());
        when(oosRepository.findAllByRegistrationId(1L)).thenReturn(List.of());

        assertThat(registrationService.getRegistrationCurrency(registration)).isNull();
    }

    @Test
    void delete_cascadesToEveryCollaboratorInOrder() {
        registrationService.delete(7L);

        verify(orcaRepository).deleteAllByRegistrationId(7L);
        verify(chargedServiceService).deleteAllByRegistrationId(7L);
        verify(accPeopleRepository).deleteAllByRegistrationRegistrationTypeRegistrationId(7L);
        verify(rrtRepository).deleteAllByRegistrationId(7L);
        verify(roomReservationService).deleteAllByRegistrationId(7L);
        verify(oosService).deleteAllByRegistrationId(7L);
        verify(workplaceService).deleteByRegistrationId(7L);
        verify(repository).deleteById(7L);
    }

    @Test
    void processUploadedRegistrations_withValidRows_savesEachRegistration() throws Exception {
        when(congressService.getById(congress.getId())).thenReturn(congress);
        when(repository.findLastRegistrationId(congress.getId())).thenReturn(null);
        when(repository.save(any(Registration.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PcsBatchUploadVm upload = batchUploadOf(congress.getId(), workbookBytes(
            new String[] {FAMILY_NAME, FIRST_NAME},
            new String[][] {
                {DOE, JANE},
                {"Smith", "John"},
            }
        ));

        List<String> messages = registrationService.processUploadedRegistrations(upload);

        assertThat(messages).hasSize(2);
        assertThat(messages.get(0)).contains("Doe, Jane");
        assertThat(messages.get(1)).contains("Smith, John");
    }

    @Test
    void processUploadedRegistrations_withUnknownHeader_reportsErrorAndSavesNothing() throws Exception {
        when(congressService.getById(congress.getId())).thenReturn(congress);

        PcsBatchUploadVm upload = batchUploadOf(congress.getId(), workbookBytes(
            new String[] {FAMILY_NAME, NOT_A_REAL_HEADER},
            new String[][] {{DOE, JANE}}
        ));

        List<String> messages = registrationService.processUploadedRegistrations(upload);

        assertThat(messages).anyMatch(m -> m.contains(NOT_A_REAL_HEADER) && m.contains("not a valid header"));
        verify(repository, never()).save(any(Registration.class));
    }

    @Test
    void processUploadedRegistrations_withMissingFamilyName_reportsRowValidationError() throws Exception {
        when(congressService.getById(congress.getId())).thenReturn(congress);

        PcsBatchUploadVm upload = batchUploadOf(congress.getId(), workbookBytes(
            new String[] {FAMILY_NAME, FIRST_NAME},
            new String[][] {{"", JANE}}
        ));

        List<String> messages = registrationService.processUploadedRegistrations(upload);

        assertThat(messages).anyMatch(m -> m.contains("Family name can not be empty"));
        verify(repository, never()).save(any(Registration.class));
    }

    @Test
    void processUploadedRegistrations_withUnknownCountryName_reportsRowValidationError() throws Exception {
        when(congressService.getById(congress.getId())).thenReturn(congress);
        when(countryRepository.findOneByName(NOWHERELAND)).thenReturn(Optional.empty());

        PcsBatchUploadVm upload = batchUploadOf(congress.getId(), workbookBytes(
            new String[] {FAMILY_NAME, FIRST_NAME, "country"},
            new String[][] {{DOE, JANE, NOWHERELAND}}
        ));

        List<String> messages = registrationService.processUploadedRegistrations(upload);

        assertThat(messages).anyMatch(m -> m.contains("Country name does not exist"));
        verify(repository, never()).save(any(Registration.class));
    }

    @Test
    void processUploadedRegistrations_withWorkplaceColumnsButNoWorkplaceName_reportsHeaderError() throws Exception {
        when(congressService.getById(congress.getId())).thenReturn(congress);

        PcsBatchUploadVm upload = batchUploadOf(congress.getId(), workbookBytes(
            new String[] {FAMILY_NAME, FIRST_NAME, "workplace_city"},
            new String[][] {{DOE, JANE, "Budapest"}}
        ));

        List<String> messages = registrationService.processUploadedRegistrations(upload);

        assertThat(messages).anyMatch(m -> m.contains("workplace_name must be in the column headers"));
    }

    @Test
    void processUploadedRegistrations_withTrailingBlankRow_skipsItWithoutError() throws Exception {
        when(congressService.getById(congress.getId())).thenReturn(congress);
        when(repository.findLastRegistrationId(congress.getId())).thenReturn(null);
        when(repository.save(any(Registration.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PcsBatchUploadVm upload = batchUploadOf(congress.getId(), workbookBytes(
            new String[] {FAMILY_NAME, FIRST_NAME},
            new String[][] {
                {DOE, JANE},
                {"", ""},
            }
        ));

        List<String> messages = registrationService.processUploadedRegistrations(upload);

        assertThat(messages).hasSize(1);
        verify(repository, times(1)).save(any(Registration.class));
    }

    private PcsBatchUploadVm batchUploadOf(Long congressId, byte[] fileBytes) {
        PcsBatchUploadVm upload = new PcsBatchUploadVm();
        upload.setCongressId(congressId);
        upload.setFile(fileBytes);
        return upload;
    }

    private byte[] workbookBytes(String[] headers, String[][] rows) throws Exception {
        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            XSSFSheet sheet = workbook.createSheet("registrations");
            XSSFRow headerRow = sheet.createRow(0);
            for (int col = 0; col < headers.length; col++) {
                headerRow.createCell(col).setCellValue(headers[col]);
            }
            for (int rowIdx = 0; rowIdx < rows.length; rowIdx++) {
                XSSFRow row = sheet.createRow(rowIdx + 1);
                for (int col = 0; col < rows[rowIdx].length; col++) {
                    row.createCell(col).setCellValue(rows[rowIdx][col]);
                }
            }
            try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
                workbook.write(out);
                return out.toByteArray();
            }
        }
    }
}
