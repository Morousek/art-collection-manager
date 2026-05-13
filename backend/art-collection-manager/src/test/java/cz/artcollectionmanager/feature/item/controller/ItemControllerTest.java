package cz.artcollectionmanager.feature.item.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import cz.artcollectionmanager.common.dto.PageResponse;
import cz.artcollectionmanager.common.exception.GlobalExceptionHandler;
import cz.artcollectionmanager.feature.collection.exception.CollectionNotFoundException;
import cz.artcollectionmanager.feature.group.service.GroupService;
import cz.artcollectionmanager.feature.item.dto.CreateItemRequest;
import cz.artcollectionmanager.feature.item.dto.ItemResponse;
import cz.artcollectionmanager.feature.item.dto.TransferItemRequest;
import cz.artcollectionmanager.feature.item.dto.TransferItemResponse;
import cz.artcollectionmanager.feature.item.dto.UpdateItemRequest;
import cz.artcollectionmanager.feature.item.exception.InventoryNumberConflictException;
import cz.artcollectionmanager.feature.item.exception.ItemNotFoundException;
import cz.artcollectionmanager.feature.item.service.ItemService;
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
import java.util.Map;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ItemControllerTest {

    @Mock ItemService itemService;
    @Mock GroupService groupService;
    @InjectMocks ItemController controller;

    MockMvc mockMvc;
    final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    static final UUID ITEM_ID = UUID.randomUUID();
    static final UUID COLLECTION_ID = UUID.randomUUID();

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

    private static ItemResponse itemResponse() {
        return new ItemResponse(ITEM_ID, "Krajina", "2026-001", COLLECTION_ID,
                Map.of(), List.of(), null, null);
    }

    // ── GET /items ───────────────────────────────────────────────────────────

    @Nested
    @DisplayName("GET /items")
    class GetAll {

        @Test
        void returns200_emptyPage() throws Exception {
            when(itemService.getAll(any(), any())).thenReturn(PageResponse.of(Page.empty()));

            mockMvc.perform(get("/items"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content").isArray());
        }

        @Test
        void passesQueryParam_toService() throws Exception {
            when(itemService.getAll(any(), any())).thenReturn(PageResponse.of(Page.empty()));

            mockMvc.perform(get("/items?query=krajina"))
                    .andExpect(status().isOk());
        }
    }

    // ── GET /items/suggest ───────────────────────────────────────────────────

    @Nested
    @DisplayName("GET /items/suggest")
    class Suggest {

        @Test
        void returns200_withList() throws Exception {
            when(itemService.suggest("kra")).thenReturn(List.of());

            mockMvc.perform(get("/items/suggest?query=kra"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$").isArray());
        }

        @Test
        void returns400_whenQueryMissing() throws Exception {
            mockMvc.perform(get("/items/suggest"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
        }
    }

    // ── GET /items/{id} ──────────────────────────────────────────────────────

    @Nested
    @DisplayName("GET /items/{id}")
    class GetById {

        @Test
        void returns200_whenFound() throws Exception {
            when(itemService.getById(ITEM_ID)).thenReturn(itemResponse());

            mockMvc.perform(get("/items/{id}", ITEM_ID))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.name").value("Krajina"));
        }

        @Test
        void returns404_whenNotFound() throws Exception {
            when(itemService.getById(ITEM_ID)).thenThrow(new ItemNotFoundException());

            mockMvc.perform(get("/items/{id}", ITEM_ID))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("ITEM_NOT_FOUND"));
        }
    }

    // ── POST /collections/{collectionId}/items ────────────────────────────────

    @Nested
    @DisplayName("POST /collections/{collectionId}/items")
    class Create {

        @Test
        void returns201_whenValid() throws Exception {
            when(itemService.create(eq(COLLECTION_ID), any())).thenReturn(itemResponse());
            CreateItemRequest req = new CreateItemRequest("Krajina", null, null);

            mockMvc.perform(post("/collections/{cid}/items", COLLECTION_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isCreated());
        }

        @Test
        void returns400_whenNameBlank() throws Exception {
            CreateItemRequest req = new CreateItemRequest("", null, null);

            mockMvc.perform(post("/collections/{cid}/items", COLLECTION_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        void returns404_whenCollectionNotFound() throws Exception {
            when(itemService.create(eq(COLLECTION_ID), any())).thenThrow(new CollectionNotFoundException());
            CreateItemRequest req = new CreateItemRequest("Krajina", null, null);

            mockMvc.perform(post("/collections/{cid}/items", COLLECTION_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isNotFound());
        }

        @Test
        void returns409_whenInventoryNumberConflict() throws Exception {
            when(itemService.create(eq(COLLECTION_ID), any())).thenThrow(new InventoryNumberConflictException());
            CreateItemRequest req = new CreateItemRequest("Krajina", "2026-001", null);

            mockMvc.perform(post("/collections/{cid}/items", COLLECTION_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("INVENTORY_NUMBER_CONFLICT"));
        }
    }

    // ── PATCH /items/{id} ────────────────────────────────────────────────────

    @Nested
    @DisplayName("PATCH /items/{id}")
    class Update {

        @Test
        void returns200_whenValid() throws Exception {
            when(itemService.update(eq(ITEM_ID), any())).thenReturn(itemResponse());
            UpdateItemRequest req = new UpdateItemRequest("Krajina", null, null);

            mockMvc.perform(patch("/items/{id}", ITEM_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isOk());
        }

        @Test
        void returns404_whenNotFound() throws Exception {
            when(itemService.update(eq(ITEM_ID), any())).thenThrow(new ItemNotFoundException());
            UpdateItemRequest req = new UpdateItemRequest("Krajina", null, null);

            mockMvc.perform(patch("/items/{id}", ITEM_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isNotFound());
        }
    }

    // ── DELETE /items/{id} ───────────────────────────────────────────────────

    @Nested
    @DisplayName("DELETE /items/{id}")
    class Delete {

        @Test
        void returns204() throws Exception {
            doNothing().when(itemService).delete(ITEM_ID);

            mockMvc.perform(delete("/items/{id}", ITEM_ID))
                    .andExpect(status().isNoContent());
        }

        @Test
        void returns404_whenNotFound() throws Exception {
            doThrow(new ItemNotFoundException()).when(itemService).delete(ITEM_ID);

            mockMvc.perform(delete("/items/{id}", ITEM_ID))
                    .andExpect(status().isNotFound());
        }
    }

    // ── GET /items/inventory-number/suggest ───────────────────────────────────

    @Nested
    @DisplayName("GET /items/inventory-number/suggest")
    class SuggestInventoryNumber {

        @Test
        void returns200_withSuggestedNumber() throws Exception {
            when(itemService.suggestInventoryNumber()).thenReturn("2026-005");

            mockMvc.perform(get("/items/inventory-number/suggest"))
                    .andExpect(status().isOk())
                    .andExpect(content().string("2026-005"));
        }
    }

    // ── POST /items/{id}/transfer ─────────────────────────────────────────────

    @Nested
    @DisplayName("POST /items/{id}/transfer")
    class Transfer {

        @Test
        void returns200_withWarnings() throws Exception {
            UUID target = UUID.randomUUID();
            when(itemService.transfer(eq(ITEM_ID), any())).thenReturn(new TransferItemResponse(List.of("warn")));
            TransferItemRequest req = new TransferItemRequest(target);

            mockMvc.perform(post("/items/{id}/transfer", ITEM_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.warnings[0]").value("warn"));
        }

        @Test
        void returns400_whenTargetNull() throws Exception {
            mockMvc.perform(post("/items/{id}/transfer", ITEM_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{}"))
                    .andExpect(status().isBadRequest());
        }
    }
}
