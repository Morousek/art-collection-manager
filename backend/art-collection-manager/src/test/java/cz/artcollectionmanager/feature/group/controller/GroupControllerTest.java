package cz.artcollectionmanager.feature.group.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import cz.artcollectionmanager.common.dto.PageResponse;
import cz.artcollectionmanager.common.exception.GlobalExceptionHandler;
import cz.artcollectionmanager.feature.group.dto.AddItemToGroupRequest;
import cz.artcollectionmanager.feature.group.dto.CreateGroupRequest;
import cz.artcollectionmanager.feature.group.dto.GroupResponse;
import cz.artcollectionmanager.feature.group.dto.UpdateGroupRequest;
import cz.artcollectionmanager.feature.group.exception.GroupNotFoundException;
import cz.artcollectionmanager.feature.group.exception.ItemAlreadyInGroupException;
import cz.artcollectionmanager.feature.group.service.GroupService;
import cz.artcollectionmanager.feature.item.exception.ItemNotFoundException;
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

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class GroupControllerTest {

    @Mock GroupService groupService;
    @InjectMocks GroupController controller;

    MockMvc mockMvc;
    final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    static final UUID GROUP_ID = UUID.randomUUID();
    static final UUID ITEM_ID = UUID.randomUUID();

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

    private static GroupResponse groupResponse() {
        return new GroupResponse(GROUP_ID, "Skupina", null, 0L, null, null);
    }

    @Nested
    @DisplayName("GET /groups")
    class GetAll {

        @Test
        void returns200_emptyPage() throws Exception {
            when(groupService.getAll(any())).thenReturn(PageResponse.of(Page.empty()));

            mockMvc.perform(get("/groups"))
                    .andExpect(status().isOk());
        }
    }

    @Nested
    @DisplayName("GET /groups/{id}")
    class GetById {

        @Test
        void returns200_whenFound() throws Exception {
            when(groupService.getById(GROUP_ID)).thenReturn(groupResponse());

            mockMvc.perform(get("/groups/{id}", GROUP_ID))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.name").value("Skupina"));
        }

        @Test
        void returns404_whenNotFound() throws Exception {
            when(groupService.getById(GROUP_ID)).thenThrow(new GroupNotFoundException());

            mockMvc.perform(get("/groups/{id}", GROUP_ID))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("GROUP_NOT_FOUND"));
        }
    }

    @Nested
    @DisplayName("POST /groups")
    class Create {

        @Test
        void returns201_whenValid() throws Exception {
            when(groupService.create(any())).thenReturn(groupResponse());

            mockMvc.perform(post("/groups")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(new CreateGroupRequest("Skupina", null))))
                    .andExpect(status().isCreated());
        }

        @Test
        void returns400_whenNameBlank() throws Exception {
            mockMvc.perform(post("/groups")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(new CreateGroupRequest("", null))))
                    .andExpect(status().isBadRequest());
        }

        @Test
        void returns400_whenNameTooLong() throws Exception {
            String tooLong = "a".repeat(256);
            mockMvc.perform(post("/groups")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(new CreateGroupRequest(tooLong, null))))
                    .andExpect(status().isBadRequest());
        }
    }

    @Nested
    @DisplayName("PUT /groups/{id}")
    class Update {

        @Test
        void returns200_whenValid() throws Exception {
            when(groupService.update(eq(GROUP_ID), any())).thenReturn(groupResponse());

            mockMvc.perform(put("/groups/{id}", GROUP_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(new UpdateGroupRequest("Renamed", null))))
                    .andExpect(status().isOk());
        }

        @Test
        void returns404_whenNotFound() throws Exception {
            when(groupService.update(eq(GROUP_ID), any())).thenThrow(new GroupNotFoundException());

            mockMvc.perform(put("/groups/{id}", GROUP_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(new UpdateGroupRequest("X", null))))
                    .andExpect(status().isNotFound());
        }
    }

    @Nested
    @DisplayName("DELETE /groups/{id}")
    class Delete {

        @Test
        void returns204() throws Exception {
            doNothing().when(groupService).delete(GROUP_ID);

            mockMvc.perform(delete("/groups/{id}", GROUP_ID))
                    .andExpect(status().isNoContent());
        }
    }

    @Nested
    @DisplayName("GET /groups/{id}/items")
    class GetItems {

        @Test
        void returns200_emptyPage() throws Exception {
            when(groupService.getItems(eq(GROUP_ID), any())).thenReturn(PageResponse.of(Page.empty()));

            mockMvc.perform(get("/groups/{id}/items", GROUP_ID))
                    .andExpect(status().isOk());
        }
    }

    @Nested
    @DisplayName("POST /groups/{id}/items")
    class AddItem {

        @Test
        void returns204_whenValid() throws Exception {
            doNothing().when(groupService).addItem(eq(GROUP_ID), any());

            mockMvc.perform(post("/groups/{id}/items", GROUP_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(new AddItemToGroupRequest(ITEM_ID))))
                    .andExpect(status().isNoContent());
        }

        @Test
        void returns400_whenItemIdNull() throws Exception {
            mockMvc.perform(post("/groups/{id}/items", GROUP_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{}"))
                    .andExpect(status().isBadRequest());
        }

        @Test
        void returns404_whenItemNotFound() throws Exception {
            doThrow(new ItemNotFoundException()).when(groupService).addItem(eq(GROUP_ID), any());

            mockMvc.perform(post("/groups/{id}/items", GROUP_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(new AddItemToGroupRequest(ITEM_ID))))
                    .andExpect(status().isNotFound());
        }

        @Test
        void returns409_whenAlreadyInGroup() throws Exception {
            doThrow(new ItemAlreadyInGroupException()).when(groupService).addItem(eq(GROUP_ID), any());

            mockMvc.perform(post("/groups/{id}/items", GROUP_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(new AddItemToGroupRequest(ITEM_ID))))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("ITEM_ALREADY_IN_GROUP"));
        }
    }

    @Nested
    @DisplayName("DELETE /groups/{id}/items/{itemId}")
    class RemoveItem {

        @Test
        void returns204() throws Exception {
            doNothing().when(groupService).removeItem(GROUP_ID, ITEM_ID);

            mockMvc.perform(delete("/groups/{id}/items/{itemId}", GROUP_ID, ITEM_ID))
                    .andExpect(status().isNoContent());
        }
    }
}
