package hu.congressline.pcs.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

import hu.congressline.pcs.domain.Congress;
import hu.congressline.pcs.domain.Country;
import hu.congressline.pcs.domain.Registration;
import hu.congressline.pcs.domain.Workplace;
import hu.congressline.pcs.repository.CountryRepository;
import hu.congressline.pcs.repository.RegistrationRepository;
import hu.congressline.pcs.repository.WorkplaceRepository;
import hu.congressline.pcs.service.dto.SimilarWorkplaceGroupDTO;
import hu.congressline.pcs.web.rest.vm.WorkplaceVM;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class WorkplaceServiceTest {

    private static final Long CONGRESS_ID = 3L;
    private static final Long REGISTRATION_ID = 5L;
    private static final Long WORKPLACE_ID = 8L;
    private static final String WORKPLACE_NAME = "Acme Ltd.";
    private static final String MUZEUM = "Nemzeti Múzeum";
    private static final String MUZEUM_WITH_ARTICLE = "A Nemzeti Muzeum";

    @Mock
    private WorkplaceRepository repository;
    @Mock
    private RegistrationRepository registrationRepository;
    @Mock
    private CountryRepository countryRepository;
    @Mock
    private CongressService congressService;

    private WorkplaceService workplaceService;

    @BeforeEach
    void setUp() {
        workplaceService = new WorkplaceService(repository, registrationRepository, countryRepository, congressService);
    }

    @Test
    void save_fromViewModel_whenNewWithCountryAndCongress_resolvesBoth() {
        WorkplaceVM viewModel = new WorkplaceVM();
        viewModel.setName(WORKPLACE_NAME);
        viewModel.setCountryId(1L);
        viewModel.setCongressId(CONGRESS_ID);

        Country country = new Country();
        country.setId(1L);
        Congress congress = new Congress();
        congress.setId(CONGRESS_ID);
        when(countryRepository.findById(1L)).thenReturn(Optional.of(country));
        when(congressService.getById(CONGRESS_ID)).thenReturn(congress);
        when(repository.save(any(Workplace.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Workplace result = workplaceService.save(viewModel);

        assertThat(result.getCountry()).isEqualTo(country);
        assertThat(result.getCongress()).isEqualTo(congress);
    }

    @Test
    void save_fromViewModel_withoutCongressId_doesNotResolveCongress() {
        WorkplaceVM viewModel = new WorkplaceVM();
        viewModel.setName(WORKPLACE_NAME);
        when(repository.save(any(Workplace.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Workplace result = workplaceService.save(viewModel);

        assertThat(result.getCongress()).isNull();
        verify(congressService, never()).getById(any());
    }

    @Test
    void deleteByRegistrationId_whenNoWorkplace_doesNothing() {
        Registration registration = new Registration();
        when(registrationRepository.findById(REGISTRATION_ID)).thenReturn(Optional.of(registration));

        workplaceService.deleteByRegistrationId(REGISTRATION_ID);

        verify(repository, never()).deleteById(any());
    }

    @Test
    void deleteByRegistrationId_whenNoOtherRegistrationUsesWorkplace_deletesIt() {
        Workplace workplace = new Workplace();
        workplace.setId(WORKPLACE_ID);
        Registration registration = new Registration();
        registration.setWorkplace(workplace);
        when(registrationRepository.findById(REGISTRATION_ID)).thenReturn(Optional.of(registration));
        when(registrationRepository.countByWorkplaceId(WORKPLACE_ID, REGISTRATION_ID)).thenReturn(0L);

        workplaceService.deleteByRegistrationId(REGISTRATION_ID);

        verify(repository).deleteById(WORKPLACE_ID);
    }

    @Test
    void deleteByRegistrationId_whenOtherRegistrationStillUsesWorkplace_doesNotDelete() {
        Workplace workplace = new Workplace();
        workplace.setId(WORKPLACE_ID);
        Registration registration = new Registration();
        registration.setWorkplace(workplace);
        when(registrationRepository.findById(REGISTRATION_ID)).thenReturn(Optional.of(registration));
        when(registrationRepository.countByWorkplaceId(WORKPLACE_ID, REGISTRATION_ID)).thenReturn(1L);

        workplaceService.deleteByRegistrationId(REGISTRATION_ID);

        verify(repository, never()).deleteById(any());
    }

    @Test
    void findByCongressId_whenIdIsNull_findsOrphanWorkplaces() {
        List<Workplace> expected = List.of(new Workplace());
        when(repository.findByCongressIsNullOrderByName()).thenReturn(expected);

        assertThat(workplaceService.findByCongressId(null)).isEqualTo(expected);
    }

    @Test
    void findByCongressId_whenIdIsZero_findsOrphanWorkplaces() {
        List<Workplace> expected = List.of(new Workplace());
        when(repository.findByCongressIsNullOrderByName()).thenReturn(expected);

        assertThat(workplaceService.findByCongressId(0L)).isEqualTo(expected);
    }

    @Test
    void findByCongressId_whenIdIsPositive_findsByCongressId() {
        List<Workplace> expected = List.of(new Workplace());
        when(repository.findByCongressIdOrderByName(CONGRESS_ID)).thenReturn(expected);

        assertThat(workplaceService.findByCongressId(CONGRESS_ID)).isEqualTo(expected);
    }

    @Test
    void merge_updatesRegistrationsThenDeletesMergedWorkplaces() {
        Workplace targetWorkplace = new Workplace();
        targetWorkplace.setId(WORKPLACE_ID);
        when(repository.findById(WORKPLACE_ID)).thenReturn(Optional.of(targetWorkplace));
        List<Long> mergingIds = List.of(10L, 11L);

        workplaceService.merge(WORKPLACE_ID, mergingIds);

        verify(registrationRepository).updateMergedWorkplaceInRegistrations(eq(targetWorkplace), eq(mergingIds));
        verify(repository).deleteById(10L);
        verify(repository).deleteById(11L);
    }

    @Test
    void migrate_copiesAllWorkplacesFromSourceCongressToTarget() {
        Congress toCongress = new Congress();
        toCongress.setId(99L);
        when(congressService.getById(99L)).thenReturn(toCongress);

        Workplace workplace = new Workplace();
        workplace.setName(WORKPLACE_NAME);
        when(repository.findByCongressIdOrderByName(1L)).thenReturn(List.of(workplace));

        workplaceService.migrate(1L, 99L);

        verify(repository, times(1)).save(any(Workplace.class));
    }

    @Test
    void findPageByCongressId_withIds_searchesOnlyThoseWorkplaces() {
        List<Long> ids = List.of(10L, 11L);

        workplaceService.findPageByCongressId(CONGRESS_ID, null, ids, Pageable.unpaged());

        verify(repository).searchByCongressIdAndIdIn(CONGRESS_ID, ids, "", Pageable.unpaged());
        verify(repository, never()).searchByCongressId(any(), any(), any());
    }

    @Test
    void findSimilarNameGroups_groupsSimilarlyNamedWorkplacesOfTheCongress() {
        when(repository.findByCongressIdOrderByName(CONGRESS_ID)).thenReturn(List.of(
            workplace(1L, MUZEUM), workplace(2L, WORKPLACE_NAME), workplace(3L, MUZEUM_WITH_ARTICLE)));

        List<SimilarWorkplaceGroupDTO> result = workplaceService.findSimilarNameGroups(CONGRESS_ID);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getIds()).containsExactly(3L, 1L);
        assertThat(result.get(0).getNames()).containsExactly(MUZEUM_WITH_ARTICLE, MUZEUM);
    }

    private static Workplace workplace(Long id, String name) {
        Workplace workplace = new Workplace();
        workplace.setId(id);
        workplace.setName(name);
        return workplace;
    }
}
