package cz.artcollectionmanager.feature.loan.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import cz.artcollectionmanager.common.dto.PageResponse;
import cz.artcollectionmanager.common.exception.GlobalExceptionHandler;
import cz.artcollectionmanager.feature.counterparty.dto.CounterpartyResponse;
import cz.artcollectionmanager.feature.counterparty.dto.CounterpartySummaryResponse;
import cz.artcollectionmanager.feature.counterparty.model.CounterpartyType;
import cz.artcollectionmanager.feature.loan.dto.CreateLoanItemRequest;
import cz.artcollectionmanager.feature.loan.dto.CreateLoanRequest;
import cz.artcollectionmanager.feature.loan.dto.LoanListItemResponse;
import cz.artcollectionmanager.feature.loan.dto.LoanResponse;
import cz.artcollectionmanager.feature.loan.dto.UpdateLoanRequest;
import cz.artcollectionmanager.feature.loan.exception.ItemAlreadyOnLoanException;
import cz.artcollectionmanager.feature.loan.exception.ItemNotAvailableException;
import cz.artcollectionmanager.feature.loan.exception.LoanAlreadyClosedException;
import cz.artcollectionmanager.feature.loan.exception.LoanItemNotFoundException;
import cz.artcollectionmanager.feature.loan.exception.LoanNotFoundException;
import cz.artcollectionmanager.feature.loan.model.LoanStatus;
import cz.artcollectionmanager.feature.loan.model.LoanType;
import cz.artcollectionmanager.feature.loan.service.LoanService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class LoanControllerTest {

    @Mock LoanService loanService;
    @InjectMocks LoanController controller;

    MockMvc mockMvc;
    final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    static final UUID LOAN_ID = UUID.randomUUID();
    static final UUID ITEM_ID = UUID.randomUUID();
    static final UUID CP_ID = UUID.randomUUID();
    static final UUID LOAN_ITEM_ID = UUID.randomUUID();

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

    private static LoanResponse loanResponse() {
        return new LoanResponse(LOAN_ID, LoanType.OUTGOING, LoanStatus.ACTIVE,
                new CounterpartyResponse(CP_ID, "Galerie", CounterpartyType.ORGANIZATION, null, null, null, null, null),
                LocalDate.now(), null, null, null, null, List.of(), null, null);
    }

    private static LoanListItemResponse loanListItem() {
        return new LoanListItemResponse(LOAN_ID, LoanType.OUTGOING, LoanStatus.ACTIVE,
                new CounterpartySummaryResponse(CP_ID, "Galerie", CounterpartyType.ORGANIZATION),
                LocalDate.now(), null, 0);
    }

    // ── GET /loans ───────────────────────────────────────────────────────────

    @Nested
    @DisplayName("GET /loans")
    class GetAll {

        @Test
        void returns200_emptyPage() throws Exception {
            when(loanService.getAll(any(), any(), any())).thenReturn(
                    PageResponse.of(Page.empty()));

            mockMvc.perform(get("/loans"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content").isArray());
        }

        @Test
        void returns200_withFilters() throws Exception {
            when(loanService.getAll(eq(LoanType.OUTGOING), eq("ACTIVE"), any()))
                    .thenReturn(PageResponse.of(new PageImpl<>(
                            List.of(loanListItem()), PageRequest.of(0, 20), 1)));

            mockMvc.perform(get("/loans?loanType=OUTGOING&status=ACTIVE"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content[0].id").value(LOAN_ID.toString()));
        }
    }

    // ── GET /loans/{id} ──────────────────────────────────────────────────────

    @Nested
    @DisplayName("GET /loans/{id}")
    class GetById {

        @Test
        void returns200_whenFound() throws Exception {
            when(loanService.getById(LOAN_ID)).thenReturn(loanResponse());

            mockMvc.perform(get("/loans/{id}", LOAN_ID))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(LOAN_ID.toString()));
        }

        @Test
        void returns404_whenNotFound() throws Exception {
            when(loanService.getById(LOAN_ID)).thenThrow(new LoanNotFoundException());

            mockMvc.perform(get("/loans/{id}", LOAN_ID))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("LOAN_NOT_FOUND"));
        }
    }

    // ── GET /items/{itemId}/loans ─────────────────────────────────────────────

    @Nested
    @DisplayName("GET /items/{itemId}/loans")
    class GetByItem {

        @Test
        void returns200_withList() throws Exception {
            when(loanService.getByItem(ITEM_ID)).thenReturn(List.of());

            mockMvc.perform(get("/items/{id}/loans", ITEM_ID))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$").isArray());
        }
    }

    // ── POST /loans ──────────────────────────────────────────────────────────

    @Nested
    @DisplayName("POST /loans")
    class Create {

        @Test
        void returns201_whenValid() throws Exception {
            when(loanService.create(any())).thenReturn(loanResponse());
            CreateLoanRequest request = new CreateLoanRequest(CP_ID, LoanType.OUTGOING, LocalDate.now(), null,
                    null, null, List.of(new CreateLoanItemRequest(ITEM_ID, null)));

            mockMvc.perform(post("/loans")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.id").value(LOAN_ID.toString()));
        }

        @Test
        void returns400_whenCounterpartyIdNull() throws Exception {
            CreateLoanRequest request = new CreateLoanRequest(null, LoanType.OUTGOING, LocalDate.now(), null,
                    null, null, List.of(new CreateLoanItemRequest(ITEM_ID, null)));

            mockMvc.perform(post("/loans")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        void returns400_whenLoanTypeNull() throws Exception {
            CreateLoanRequest request = new CreateLoanRequest(CP_ID, null, LocalDate.now(), null,
                    null, null, List.of(new CreateLoanItemRequest(ITEM_ID, null)));

            mockMvc.perform(post("/loans")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        void returns400_whenItemsEmpty() throws Exception {
            CreateLoanRequest request = new CreateLoanRequest(CP_ID, LoanType.OUTGOING, LocalDate.now(), null,
                    null, null, List.of());

            mockMvc.perform(post("/loans")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        void returns409_whenItemAlreadyOnLoan() throws Exception {
            when(loanService.create(any())).thenThrow(new ItemAlreadyOnLoanException());
            CreateLoanRequest request = new CreateLoanRequest(CP_ID, LoanType.OUTGOING, LocalDate.now(), null,
                    null, null, List.of(new CreateLoanItemRequest(ITEM_ID, null)));

            mockMvc.perform(post("/loans")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("ITEM_ALREADY_ON_LOAN"));
        }

        @Test
        void returns409_whenItemNotAvailable() throws Exception {
            when(loanService.create(any())).thenThrow(new ItemNotAvailableException());
            CreateLoanRequest request = new CreateLoanRequest(CP_ID, LoanType.INCOMING, LocalDate.now(), null,
                    null, null, List.of(new CreateLoanItemRequest(ITEM_ID, null)));

            mockMvc.perform(post("/loans")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("ITEM_NOT_AVAILABLE"));
        }
    }

    // ── PATCH /loans/{id} ────────────────────────────────────────────────────

    @Nested
    @DisplayName("PATCH /loans/{id}")
    class Update {

        @Test
        void returns200_whenValid() throws Exception {
            when(loanService.update(eq(LOAN_ID), any())).thenReturn(loanResponse());
            UpdateLoanRequest request = new UpdateLoanRequest(LocalDate.now().plusDays(30), "Účel", "Notes");

            mockMvc.perform(patch("/loans/{id}", LOAN_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk());
        }

        @Test
        void returns404_whenNotFound() throws Exception {
            when(loanService.update(eq(LOAN_ID), any())).thenThrow(new LoanNotFoundException());

            mockMvc.perform(patch("/loans/{id}", LOAN_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{}"))
                    .andExpect(status().isNotFound());
        }
    }

    // ── POST /loans/{id}/return ──────────────────────────────────────────────

    @Nested
    @DisplayName("POST /loans/{id}/return")
    class ReturnLoan {

        @Test
        void returns200_withoutBody() throws Exception {
            when(loanService.returnLoan(eq(LOAN_ID), any())).thenReturn(loanResponse());

            mockMvc.perform(post("/loans/{id}/return", LOAN_ID))
                    .andExpect(status().isOk());
        }

        @Test
        void returns200_withReturnedAtBody() throws Exception {
            when(loanService.returnLoan(eq(LOAN_ID), any())).thenReturn(loanResponse());

            mockMvc.perform(post("/loans/{id}/return", LOAN_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"returnedAt\":\"2026-04-15\"}"))
                    .andExpect(status().isOk());
        }

        @Test
        void returns409_whenAlreadyClosed() throws Exception {
            when(loanService.returnLoan(eq(LOAN_ID), any())).thenThrow(new LoanAlreadyClosedException());

            mockMvc.perform(post("/loans/{id}/return", LOAN_ID))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("LOAN_ALREADY_CLOSED"));
        }
    }

    // ── POST /loans/{id}/items/{loanItemId}/return ───────────────────────────

    @Nested
    @DisplayName("POST /loans/{id}/items/{loanItemId}/return")
    class ReturnLoanItem {

        @Test
        void returns200_whenValid() throws Exception {
            when(loanService.returnLoanItem(eq(LOAN_ID), eq(LOAN_ITEM_ID), any())).thenReturn(loanResponse());

            mockMvc.perform(post("/loans/{id}/items/{liId}/return", LOAN_ID, LOAN_ITEM_ID))
                    .andExpect(status().isOk());
        }

        @Test
        void returns404_whenLoanItemNotFound() throws Exception {
            when(loanService.returnLoanItem(eq(LOAN_ID), eq(LOAN_ITEM_ID), any()))
                    .thenThrow(new LoanItemNotFoundException());

            mockMvc.perform(post("/loans/{id}/items/{liId}/return", LOAN_ID, LOAN_ITEM_ID))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("LOAN_ITEM_NOT_FOUND"));
        }
    }
}
