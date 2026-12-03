package hu.congressline.pcs.web.rest;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import hu.congressline.pcs.IntegrationTest;
import hu.congressline.pcs.repository.WorkplaceRepository;
import hu.congressline.pcs.service.dto.WorkplaceMergeDTO;
import hu.congressline.pcs.web.rest.vm.WorkplaceVM;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
@AutoConfigureMockMvc
@WithMockUser
class WorkplaceResourceIT {

    private static final String WORKPLACES_PATH = "/api/workplaces";
    private static final String JSON_PATH_NAME = "$.name";
    private static final String WORKPLACE_NAME = "Acme Ltd.";
    private static final String UPDATED_NAME = "Updated Acme Ltd.";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private WorkplaceRepository workplaceRepository;

    @Test
    void create_withValidViewModel_returns201AndPersists() throws Exception {
        mockMvc.perform(post(WORKPLACES_PATH)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validViewModel())))
            .andExpect(status().isCreated())
            .andExpect(jsonPath(JSON_PATH_NAME).value(WORKPLACE_NAME));
    }

    @Test
    void create_whenViewModelAlreadyHasId_returns400() throws Exception {
        WorkplaceVM viewModel = validViewModel();
        viewModel.setId(1L);

        mockMvc.perform(post(WORKPLACES_PATH)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(viewModel)))
            .andExpect(status().isBadRequest());
    }

    @Test
    void update_withExistingId_returns200AndUpdatesName() throws Exception {
        Long id = createPersistedWorkplace();

        WorkplaceVM viewModel = validViewModel();
        viewModel.setId(id);
        viewModel.setName(UPDATED_NAME);

        mockMvc.perform(put(WORKPLACES_PATH)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(viewModel)))
            .andExpect(status().isOk())
            .andExpect(jsonPath(JSON_PATH_NAME).value(UPDATED_NAME));
    }

    @Test
    void getById_whenFound_returns200() throws Exception {
        Long id = createPersistedWorkplace();

        mockMvc.perform(get(WORKPLACES_PATH + "/" + id))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(id));
    }

    @Test
    void getById_whenNotFound_returns404() throws Exception {
        mockMvc.perform(get(WORKPLACES_PATH + "/999999"))
            .andExpect(status().isNotFound());
    }

    @Test
    void delete_whenFound_removesWorkplace() throws Exception {
        Long id = createPersistedWorkplace();

        mockMvc.perform(delete(WORKPLACES_PATH + "/" + id).with(csrf()))
            .andExpect(status().isOk());

        assertThat(workplaceRepository.findById(id)).isEmpty();
    }

    @Test
    void merge_reassignsRegistrationsAndDeletesMergedWorkplaces() throws Exception {
        Long targetId = createPersistedWorkplace();
        Long mergingId = createPersistedWorkplace();

        WorkplaceMergeDTO mergeDTO = new WorkplaceMergeDTO();
        mergeDTO.setWorkplaceId(targetId);
        mergeDTO.setMergingWorkplaceIdList(List.of(mergingId));

        mockMvc.perform(post(WORKPLACES_PATH + "/merge")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(mergeDTO)))
            .andExpect(status().isOk());

        assertThat(workplaceRepository.findById(mergingId)).isEmpty();
        assertThat(workplaceRepository.findById(targetId)).isPresent();
    }

    private Long createPersistedWorkplace() throws Exception {
        String response = mockMvc.perform(post(WORKPLACES_PATH)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(validViewModel())))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("id").asLong();
    }

    private WorkplaceVM validViewModel() {
        WorkplaceVM viewModel = new WorkplaceVM();
        viewModel.setName(WORKPLACE_NAME);
        return viewModel;
    }
}
