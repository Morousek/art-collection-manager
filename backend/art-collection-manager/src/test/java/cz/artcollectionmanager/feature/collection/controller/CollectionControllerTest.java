package cz.artcollectionmanager.feature.collection.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import cz.artcollectionmanager.common.exception.GlobalExceptionHandler;
import cz.artcollectionmanager.feature.collection.dto.*;
import cz.artcollectionmanager.feature.collection.exception.CollectionNotFoundException;
import cz.artcollectionmanager.feature.collection.model.AttributeDataType;
import cz.artcollectionmanager.feature.collection.model.CollectionType;
import cz.artcollectionmanager.feature.collection.service.CollectionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Standalone MockMvc — no Spring context, no security setup required.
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

    private CollectionResponse collectionResponse(UUID id, String name) {
        return new CollectionResponse(id, name, null, CollectionType.ARTWORK, null, null, id, 0L, 0L, null, null);
    }

    private CollectionAttributeResponse attributeResponse(UUID id, String name) {
        return new CollectionAttributeResponse(id, name, "test_key", AttributeDataType.TEXT, false, 0, false, null, List.of());
    }

    // ── GET /collections ─────────────────────────────────────────────────────

    @Test
    void getAll_returns200WithList() throws Exception {
        when(collectionService.getAll()).thenReturn(List.of(collectionResponse(COL_ID, "Obrazy")));

        mockMvc.perform(get("/collections"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(COL_ID.toString()))
                .andExpect(jsonPath("$[0].name").value("Obrazy"));
    }

    // ── POST /collections ────────────────────────────────────────────────────

    @Test
    void create_returns201_whenValid() throws Exception {
        when(collectionService.create(any())).thenReturn(collectionResponse(COL_ID, "Obrazy"));
        var request = new CreateCollectionRequest("Obrazy", null, CollectionType.ARTWORK, null);

        mockMvc.perform(post("/collections")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(COL_ID.toString()));
    }

    @Test
    void create_returns400_whenNameBlank() throws Exception {
        var request = new CreateCollectionRequest("", null, CollectionType.ARTWORK, null);

        mockMvc.perform(post("/collections")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void create_returns400_whenTypeNull() throws Exception {
        var body = "{\"name\":\"Obrazy\"}";

        mockMvc.perform(post("/collections")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    // ── GET /collections/{id} ────────────────────────────────────────────────

    @Test
    void getById_returns200_whenFound() throws Exception {
        when(collectionService.getById(COL_ID)).thenReturn(collectionResponse(COL_ID, "Obrazy"));

        mockMvc.perform(get("/collections/{id}", COL_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Obrazy"));
    }

    @Test
    void getById_returns404_whenNotFound() throws Exception {
        when(collectionService.getById(COL_ID)).thenThrow(new CollectionNotFoundException());

        mockMvc.perform(get("/collections/{id}", COL_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("COLLECTION_NOT_FOUND"));
    }

    // ── DELETE /collections/{id} ─────────────────────────────────────────────

    @Test
    void delete_returns204() throws Exception {
        doNothing().when(collectionService).delete(COL_ID);

        mockMvc.perform(delete("/collections/{id}", COL_ID))
                .andExpect(status().isNoContent());
    }

    @Test
    void delete_returns404_whenNotFound() throws Exception {
        doThrow(new CollectionNotFoundException()).when(collectionService).delete(COL_ID);

        mockMvc.perform(delete("/collections/{id}", COL_ID))
                .andExpect(status().isNotFound());
    }

    // ── POST /collections/{id}/attributes ────────────────────────────────────

    @Test
    void createAttribute_returns201_whenValid() throws Exception {
        when(collectionService.createAttribute(eq(COL_ID), any())).thenReturn(attributeResponse(ATTR_ID, "Rok vzniku"));
        var request = new CreateAttributeRequest("Rok vzniku", AttributeDataType.NUMBER, false, null, null);

        mockMvc.perform(post("/collections/{id}/attributes", COL_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.key").value("test_key"));
    }

    @Test
    void createAttribute_returns400_whenNameBlank() throws Exception {
        var request = new CreateAttributeRequest("", AttributeDataType.TEXT, false, null, null);

        mockMvc.perform(post("/collections/{id}/attributes", COL_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test
    void createAttribute_returns400_whenDataTypeNull() throws Exception {
        var body = "{\"name\":\"Rok\"}";

        mockMvc.perform(post("/collections/{id}/attributes", COL_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    // ── PATCH /collections/{id}/attributes/reorder ────────────────────────────

    @Test
    void reorderAttributes_returns204() throws Exception {
        doNothing().when(collectionService).reorderAttributes(eq(COL_ID), any());
        var request = new ReorderAttributesRequest(
                List.of(new ReorderAttributesRequest.Item(ATTR_ID, 0)));

        mockMvc.perform(patch("/collections/{id}/attributes/reorder", COL_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNoContent());
    }
}
