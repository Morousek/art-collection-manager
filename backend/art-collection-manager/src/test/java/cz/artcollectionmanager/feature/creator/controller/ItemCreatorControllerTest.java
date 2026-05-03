package cz.artcollectionmanager.feature.creator.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import cz.artcollectionmanager.common.exception.GlobalExceptionHandler;
import cz.artcollectionmanager.feature.creator.dto.AddItemCreatorRequest;
import cz.artcollectionmanager.feature.creator.dto.ItemCreatorResponse;
import cz.artcollectionmanager.feature.creator.exception.ItemCreatorAlreadyExistsException;
import cz.artcollectionmanager.feature.creator.exception.ItemCreatorNotFoundException;
import cz.artcollectionmanager.feature.creator.model.CreatorType;
import cz.artcollectionmanager.feature.creator.service.ItemCreatorService;
import cz.artcollectionmanager.feature.item.exception.ItemNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ItemCreatorControllerTest {

    @Mock ItemCreatorService itemCreatorService;
    @InjectMocks ItemCreatorController controller;

    MockMvc mockMvc;
    final ObjectMapper objectMapper = new ObjectMapper();

    static final UUID ITEM_ID = UUID.randomUUID();
    static final UUID CREATOR_ID = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mockMvc = MockMvcBuilders
                .standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Nested
    @DisplayName("POST /items/{itemId}/creators")
    class Add {

        @Test
        void returns201_whenValid() throws Exception {
            when(itemCreatorService.add(eq(ITEM_ID), any())).thenReturn(
                    new ItemCreatorResponse(CREATOR_ID, "Picasso", CreatorType.INDIVIDUAL, "painter"));

            mockMvc.perform(post("/items/{id}/creators", ITEM_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(
                                    new AddItemCreatorRequest(CREATOR_ID, "painter"))))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.role").value("painter"));
        }

        @Test
        void returns400_whenCreatorIdNull() throws Exception {
            mockMvc.perform(post("/items/{id}/creators", ITEM_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"role\":\"painter\"}"))
                    .andExpect(status().isBadRequest());
        }

        @Test
        void returns404_whenItemNotFound() throws Exception {
            when(itemCreatorService.add(eq(ITEM_ID), any())).thenThrow(new ItemNotFoundException());

            mockMvc.perform(post("/items/{id}/creators", ITEM_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(
                                    new AddItemCreatorRequest(CREATOR_ID, null))))
                    .andExpect(status().isNotFound());
        }

        @Test
        void returns409_whenAlreadyExists() throws Exception {
            when(itemCreatorService.add(eq(ITEM_ID), any())).thenThrow(new ItemCreatorAlreadyExistsException());

            mockMvc.perform(post("/items/{id}/creators", ITEM_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(
                                    new AddItemCreatorRequest(CREATOR_ID, null))))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("ITEM_CREATOR_ALREADY_EXISTS"));
        }
    }

    @Nested
    @DisplayName("DELETE /items/{itemId}/creators/{creatorId}")
    class Remove {

        @Test
        void returns204() throws Exception {
            doNothing().when(itemCreatorService).remove(ITEM_ID, CREATOR_ID);

            mockMvc.perform(delete("/items/{id}/creators/{cid}", ITEM_ID, CREATOR_ID))
                    .andExpect(status().isNoContent());
        }

        @Test
        void returns404_whenAssociationMissing() throws Exception {
            doThrow(new ItemCreatorNotFoundException()).when(itemCreatorService).remove(ITEM_ID, CREATOR_ID);

            mockMvc.perform(delete("/items/{id}/creators/{cid}", ITEM_ID, CREATOR_ID))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("ITEM_CREATOR_NOT_FOUND"));
        }
    }
}
