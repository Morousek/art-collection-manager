package cz.artcollectionmanager.feature.collection.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import cz.artcollectionmanager.common.exception.GlobalExceptionHandler;
import cz.artcollectionmanager.feature.collection.dto.AttributeOptionDto;
import cz.artcollectionmanager.feature.collection.dto.CollectionAttributeResponse;
import cz.artcollectionmanager.feature.collection.dto.CollectionResponse;
import cz.artcollectionmanager.feature.collection.dto.CreateAttributeRequest;
import cz.artcollectionmanager.feature.collection.dto.CreateCollectionRequest;
import cz.artcollectionmanager.feature.collection.dto.ReorderAttributesRequest;
import cz.artcollectionmanager.feature.collection.dto.UpdateAttributeRequest;
import cz.artcollectionmanager.feature.collection.dto.UpdateCollectionRequest;
import cz.artcollectionmanager.feature.collection.exception.CollectionNotEmptyException;
import cz.artcollectionmanager.feature.collection.exception.CollectionNotFoundException;
import cz.artcollectionmanager.feature.collection.exception.DuplicateAttributeKeyException;
import cz.artcollectionmanager.feature.collection.exception.SystemAttributeCannotBeUpdatedException;
import cz.artcollectionmanager.feature.collection.model.AttributeDataType;
import cz.artcollectionmanager.feature.collection.model.AttributeSection;
import cz.artcollectionmanager.feature.collection.model.CollectionType;
import cz.artcollectionmanager.feature.collection.service.CollectionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class CollectionControllerTest {

    @Mock CollectionService collectionService;
    @InjectMocks CollectionController controller;

    MockMvc mockMvc;
    final ObjectMapper objectMapper = new ObjectMapper();

    static final UUID COL_ID = UUID.randomUUID();
    static final UUID ATTR_ID = UUID.randomUUID();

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

    private static CollectionResponse collectionResponse(UUID id, String name) {
        return new CollectionResponse(id, name, null, CollectionType.ARTWORK, null, null, id, 0L, 0L, null, null);
    }

    private static CollectionAttributeResponse attributeResponse(UUID id, String name) {
        return new CollectionAttributeResponse(id, name, "test_key", AttributeDataType.TEXT, false, 0, false, null, List.of());
    }

    // ── GET /collections ─────────────────────────────────────────────────────

    @Nested
    @DisplayName("GET /collections")
    class GetAll {

        @Test
        void returns200_withList() throws Exception {
            when(collectionService.getAll()).thenReturn(List.of(collectionResponse(COL_ID, "Obrazy")));

            mockMvc.perform(get("/collections"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].id").value(COL_ID.toString()))
                    .andExpect(jsonPath("$[0].name").value("Obrazy"));
        }

        @Test
        void returns200_withEmptyList_whenNoCollections() throws Exception {
            when(collectionService.getAll()).thenReturn(List.of());

            mockMvc.perform(get("/collections"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$").isArray())
                    .andExpect(jsonPath("$.length()").value(0));
        }
    }

    // ── POST /collections ────────────────────────────────────────────────────

    @Nested
    @DisplayName("POST /collections")
    class Create {

        @Test
        void returns201_andDelegatesToService() throws Exception {
            when(collectionService.create(any())).thenReturn(collectionResponse(COL_ID, "Obrazy"));
            var request = new CreateCollectionRequest("Obrazy", null, CollectionType.ARTWORK, null);

            mockMvc.perform(post("/collections")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").value(COL_ID.toString()));

            ArgumentCaptor<CreateCollectionRequest> captor = ArgumentCaptor.forClass(CreateCollectionRequest.class);
            verify(collectionService).create(captor.capture());
            assertThat(captor.getValue().name()).isEqualTo("Obrazy");
            assertThat(captor.getValue().type()).isEqualTo(CollectionType.ARTWORK);
        }

        @Test
        void returns400_whenNameBlank() throws Exception {
            var request = new CreateCollectionRequest("", null, CollectionType.ARTWORK, null);

            mockMvc.perform(post("/collections")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        }

        @Test
        void returns400_whenTypeNull() throws Exception {
            var body = "{\"name\":\"Obrazy\"}";

            mockMvc.perform(post("/collections")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest());
        }

        @Test
        void returns400_whenBodyMalformed() throws Exception {
            mockMvc.perform(post("/collections")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{invalid json"))
                    .andExpect(status().isBadRequest());
        }
    }

    // ── GET /collections/{id} ────────────────────────────────────────────────

    @Nested
    @DisplayName("GET /collections/{id}")
    class GetById {

        @Test
        void returns200_whenFound() throws Exception {
            when(collectionService.getById(COL_ID)).thenReturn(collectionResponse(COL_ID, "Obrazy"));

            mockMvc.perform(get("/collections/{id}", COL_ID))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.name").value("Obrazy"));
        }

        @Test
        void returns404_whenNotFound() throws Exception {
            when(collectionService.getById(COL_ID)).thenThrow(new CollectionNotFoundException());

            mockMvc.perform(get("/collections/{id}", COL_ID))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("COLLECTION_NOT_FOUND"));
        }

        @Test
        void returns400_whenIdNotValidUuid() throws Exception {
            mockMvc.perform(get("/collections/{id}", "not-a-uuid"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
        }
    }

    // ── PUT /collections/{id} ────────────────────────────────────────────────

    @Nested
    @DisplayName("PUT /collections/{id}")
    class Update {

        @Test
        void returns200_whenValid() throws Exception {
            when(collectionService.update(eq(COL_ID), any())).thenReturn(collectionResponse(COL_ID, "Renamed"));
            var request = new UpdateCollectionRequest("Renamed", "New desc");

            mockMvc.perform(put("/collections/{id}", COL_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.name").value("Renamed"));
        }

        @Test
        void returns400_whenNameBlank() throws Exception {
            var request = new UpdateCollectionRequest("", null);

            mockMvc.perform(put("/collections/{id}", COL_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        void returns404_whenServiceThrowsNotFound() throws Exception {
            when(collectionService.update(eq(COL_ID), any())).thenThrow(new CollectionNotFoundException());
            var request = new UpdateCollectionRequest("Renamed", null);

            mockMvc.perform(put("/collections/{id}", COL_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isNotFound());
        }
    }

    // ── DELETE /collections/{id} ─────────────────────────────────────────────

    @Nested
    @DisplayName("DELETE /collections/{id}")
    class Delete {

        @Test
        void returns204() throws Exception {
            doNothing().when(collectionService).delete(COL_ID);

            mockMvc.perform(delete("/collections/{id}", COL_ID))
                    .andExpect(status().isNoContent());
        }

        @Test
        void returns404_whenNotFound() throws Exception {
            doThrow(new CollectionNotFoundException()).when(collectionService).delete(COL_ID);

            mockMvc.perform(delete("/collections/{id}", COL_ID))
                    .andExpect(status().isNotFound());
        }

        @Test
        void returns422_whenCollectionNotEmpty() throws Exception {
            doThrow(new CollectionNotEmptyException()).when(collectionService).delete(COL_ID);

            mockMvc.perform(delete("/collections/{id}", COL_ID))
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.code").value("COLLECTION_NOT_EMPTY"));
        }
    }

    // ── POST /collections/{id}/attributes ────────────────────────────────────

    @Nested
    @DisplayName("POST /collections/{id}/attributes")
    class CreateAttribute {

        @Test
        void returns201_whenValid() throws Exception {
            when(collectionService.createAttribute(eq(COL_ID), any()))
                    .thenReturn(attributeResponse(ATTR_ID, "Rok vzniku"));
            var request = new CreateAttributeRequest("Rok vzniku", AttributeDataType.NUMBER, false, null, null);

            mockMvc.perform(post("/collections/{id}/attributes", COL_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.key").value("test_key"));
        }

        @Test
        void returns400_whenNameBlank() throws Exception {
            var request = new CreateAttributeRequest("", AttributeDataType.TEXT, false, null, null);

            mockMvc.perform(post("/collections/{id}/attributes", COL_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        }

        @Test
        void returns400_whenDataTypeNull() throws Exception {
            var body = "{\"name\":\"Rok\"}";

            mockMvc.perform(post("/collections/{id}/attributes", COL_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest());
        }

        @Test
        void returns409_whenDuplicateKey() throws Exception {
            when(collectionService.createAttribute(eq(COL_ID), any()))
                    .thenThrow(new DuplicateAttributeKeyException());
            var request = new CreateAttributeRequest("Název", AttributeDataType.TEXT, false, null, null);

            mockMvc.perform(post("/collections/{id}/attributes", COL_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("COLLECTION_ATTRIBUTE_KEY_EXISTS"));
        }

        @Test
        void acceptsSection_whenProvided() throws Exception {
            when(collectionService.createAttribute(eq(COL_ID), any()))
                    .thenReturn(attributeResponse(ATTR_ID, "Rok"));
            var request = new CreateAttributeRequest("Rok", AttributeDataType.NUMBER, false, null, AttributeSection.PARAMETERS);

            mockMvc.perform(post("/collections/{id}/attributes", COL_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated());

            ArgumentCaptor<CreateAttributeRequest> captor = ArgumentCaptor.forClass(CreateAttributeRequest.class);
            verify(collectionService).createAttribute(eq(COL_ID), captor.capture());
            assertThat(captor.getValue().section()).isEqualTo(AttributeSection.PARAMETERS);
        }
    }

    // ── PUT /collections/{id}/attributes/{attrId} ────────────────────────────

    @Nested
    @DisplayName("PUT /collections/{id}/attributes/{attrId}")
    class UpdateAttribute {

        @Test
        void returns200_whenValid() throws Exception {
            when(collectionService.updateAttribute(eq(COL_ID), eq(ATTR_ID), any()))
                    .thenReturn(attributeResponse(ATTR_ID, "Updated"));
            var request = new UpdateAttributeRequest("Updated", true, null, null);

            mockMvc.perform(put("/collections/{id}/attributes/{attrId}", COL_ID, ATTR_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk());
        }

        @Test
        void returns403_whenSystemAttribute() throws Exception {
            when(collectionService.updateAttribute(eq(COL_ID), eq(ATTR_ID), any()))
                    .thenThrow(new SystemAttributeCannotBeUpdatedException());
            var request = new UpdateAttributeRequest("X", false, null, null);

            mockMvc.perform(put("/collections/{id}/attributes/{attrId}", COL_ID, ATTR_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("SYSTEM_ATTRIBUTE_CANNOT_BE_UPDATED"));
        }
    }

    // ── DELETE /collections/{id}/attributes/{attrId} ─────────────────────────

    @Nested
    @DisplayName("DELETE /collections/{id}/attributes/{attrId}")
    class DeleteAttribute {

        @Test
        void returns204() throws Exception {
            doNothing().when(collectionService).deleteAttribute(COL_ID, ATTR_ID);

            mockMvc.perform(delete("/collections/{id}/attributes/{attrId}", COL_ID, ATTR_ID))
                    .andExpect(status().isNoContent());
        }
    }

    // ── PATCH /collections/{id}/attributes/reorder ────────────────────────────

    @Nested
    @DisplayName("PATCH /collections/{id}/attributes/reorder")
    class ReorderAttributes {

        @Test
        void returns204() throws Exception {
            doNothing().when(collectionService).reorderAttributes(eq(COL_ID), any());
            var request = new ReorderAttributesRequest(
                    List.of(new ReorderAttributesRequest.Item(ATTR_ID, 0)));

            mockMvc.perform(patch("/collections/{id}/attributes/reorder", COL_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isNoContent());
        }
    }
}
