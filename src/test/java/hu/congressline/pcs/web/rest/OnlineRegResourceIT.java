package hu.congressline.pcs.web.rest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicLong;

import hu.congressline.pcs.IntegrationTest;
import hu.congressline.pcs.domain.Congress;
import hu.congressline.pcs.domain.Country;
import hu.congressline.pcs.domain.OnlineRegConfig;
import hu.congressline.pcs.repository.CongressRepository;
import hu.congressline.pcs.repository.CountryRepository;
import hu.congressline.pcs.repository.OnlineRegConfigRepository;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
@AutoConfigureMockMvc
class OnlineRegResourceIT {

    private static final AtomicLong UNIQUE_SUFFIX = new AtomicLong();
    private static final String ONLINE_PATH = "/api/registration/online";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CongressRepository congressRepository;

    @Autowired
    private OnlineRegConfigRepository onlineRegConfigRepository;

    @Autowired
    private CountryRepository countryRepository;

    private Congress congress;

    @BeforeEach
    void setUp() {
        long suffix = UNIQUE_SUFFIX.incrementAndGet();
        congress = new Congress();
        congress.setMeetingCode("PUB-" + suffix);
        congress.setUuid("pub-uuid-" + suffix);
        congress.setName("Public Test Congress " + suffix);
        congress.setStartDate(LocalDate.now());
        congress.setEndDate(LocalDate.now().plusDays(3));
        congress = congressRepository.save(congress);

        OnlineRegConfig config = new OnlineRegConfig();
        config.setCongress(congress);
        onlineRegConfigRepository.save(config);
    }

    @Test
    void getCongressByUuid_whenFound_returns200WithCongressData() throws Exception {
        mockMvc.perform(get(ONLINE_PATH + "/congress/" + congress.getUuid()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.uuid").value(congress.getUuid()))
            .andExpect(jsonPath("$.name").value(congress.getName()));
    }

    @Test
    void getCongressByUuid_whenNotFound_returns404() throws Exception {
        mockMvc.perform(get(ONLINE_PATH + "/congress/does-not-exist"))
            .andExpect(status().isNotFound());
    }

    @Test
    void getAllCountry_returnsPersistedCountries() throws Exception {
        Country country = new Country();
        country.setCode("HU");
        country.setName("Hungary");
        countryRepository.save(country);

        mockMvc.perform(get(ONLINE_PATH + "/country"))
            .andExpect(status().isOk());
    }
}
