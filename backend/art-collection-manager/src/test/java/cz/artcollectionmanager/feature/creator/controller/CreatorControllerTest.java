package cz.artcollectionmanager.feature.creator.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import cz.artcollectionmanager.common.dto.PageResponse;
import cz.artcollectionmanager.common.exception.GlobalExceptionHandler;
import cz.artcollectionmanager.feature.creator.dto.CreateCreatorRequest;
import cz.artcollectionmanager.feature.creator.dto.CreatorResponse;
import cz.artcollectionmanager.feature.creator.dto.UpdateCreatorRequest;
import cz.artcollectionmanager.feature.creator.exception.CreatorNotFoundException;
import cz.artcollectionmanager.feature.creator.model.CreatorType;
import cz.artcollectionmanager.feature.creator.service.CreatorService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class CreatorControllerTest {

    @Mock CreatorService creatorService;
    @InjectMocks CreatorController controller;

    MockMvc mockMvc;
    final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    static final UUID CREATOR_ID = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mockMvc = MockMvcBuilders
                .standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver())
                .build();
    }

    private static CreatorResponse creatorResponse() {
        return new CreatorResponse(CREATOR_ID, CreatorType.INDIVIDUAL, "Pablo", "Picasso",
                "Picasso, Pablo", null, null, null, null, null, null);
    }

    @Nested
    @DisplayName("GET /creators")
    class GetAll {

        @Test
        void returns200_emptyPage() throws Exception {
            when(creatorService.getAll(any(), any())).thenReturn(PageResponse.of(Page.empty()));

            mockMvc.perform(get("/creators"))
                    .andExpect(status().isOk());
        }

        @Test
        void passesQueryParam() throws Exception {
            when(creatorService.getAll(eq("pic"), any())).thenReturn(PageResponse.of(Page.empty()));

            mockMvc.perform(get("/creators?query=pic"))
                    .andExpect(status().isOk());
        }
    }

    @Nested
    @DisplayName("GET /creators/suggest")
    class Suggest {

        @Test
        void returns200_withList() throws Exception {
            when(creatorService.suggest("pic")).thenReturn(List.of());

            mockMvc.perform(get("/creators/suggest?query=pic"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$").isArray());
        }

        @Test
        void returns400_whenQueryMissing() throws Exception {
            mockMvc.perform(get("/creators/suggest"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
        }
    }

    @Nested
    @DisplayName("GET /creators/{id}")
    class GetById {

        @Test
        void returns200_whenFound() throws Exception {
            when(creatorService.getById(CREATOR_ID)).thenReturn(creatorResponse());

            mockMvc.perform(get("/creators/{id}", CREATOR_ID))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.name").value("Picasso, Pablo"));
        }

        @Test
        void returns404_whenNotFound() throws Exception {
            when(creatorService.getById(CREATOR_ID)).thenThrow(new CreatorNotFoundException());

            mockMvc.perform(get("/creators/{id}", CREATOR_ID))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("CREATOR_NOT_FOUND"));
        }
    }

    @Nested
    @DisplayName("POST /creators")
    class Create {

        @Test
        void returns201_forIndividual() throws Exception {
            when(creatorService.create(any())).thenReturn(creatorResponse());
            CreateCreatorRequest req = new CreateCreatorRequest(CreatorType.INDIVIDUAL,
                    "Pablo", "Picasso", null, null, null, null, null);

            mockMvc.perform(post("/creators")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isCreated());
        }

        @Test
        void returns201_forOrganization() throws Exception {
            when(creatorService.create(any())).thenReturn(creatorResponse());
            CreateCreatorRequest req = new CreateCreatorRequest(CreatorType.ORGANIZATION,
                    null, null, "Galerie", null, null, null, null);

            mockMvc.perform(post("/creators")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isCreated());
        }

        @Test
        void returns400_whenTypeNull() throws Exception {
            mockMvc.perform(post("/creators")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"firstName\":\"X\",\"lastName\":\"Y\"}"))
                    .andExpect(status().isBadRequest());
        }
    }

    @Nested
    @DisplayName("PATCH /creators/{id}")
    class Update {

        @Test
        void returns200_whenValid() throws Exception {
            when(creatorService.update(eq(CREATOR_ID), any())).thenReturn(creatorResponse());
            UpdateCreatorRequest req = new UpdateCreatorRequest(CreatorType.INDIVIDUAL,
                    "Pablo", "Picasso", null, 1881, 1973, "ES", null);

            mockMvc.perform(patch("/creators/{id}", CREATOR_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isOk());
        }

        @Test
        void returns404_whenNotFound() throws Exception {
            when(creatorService.update(eq(CREATOR_ID), any())).thenThrow(new CreatorNotFoundException());
            UpdateCreatorRequest req = new UpdateCreatorRequest(CreatorType.INDIVIDUAL,
                    "X", "Y", null, null, null, null, null);

            mockMvc.perform(patch("/creators/{id}", CREATOR_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isNotFound());
        }
    }

    @Nested
    @DisplayName("DELETE /creators/{id}")
    class Delete {

        @Test
        void returns204() throws Exception {
            doNothing().when(creatorService).delete(CREATOR_ID);

            mockMvc.perform(delete("/creators/{id}", CREATOR_ID))
                    .andExpect(status().isNoContent());
        }

        @Test
        void returns404_whenNotFound() throws Exception {
            doThrow(new CreatorNotFoundException()).when(creatorService).delete(CREATOR_ID);

            mockMvc.perform(delete("/creators/{id}", CREATOR_ID))
                    .andExpect(status().isNotFound());
        }
    }
}
