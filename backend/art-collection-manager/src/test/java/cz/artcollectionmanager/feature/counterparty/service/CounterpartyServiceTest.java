package cz.artcollectionmanager.feature.counterparty.service;

import cz.artcollectionmanager.common.tenant.TenantContext;
import cz.artcollectionmanager.feature.counterparty.dto.CreateCounterpartyRequest;
import cz.artcollectionmanager.feature.counterparty.exception.CounterpartyHasLoansException;
import cz.artcollectionmanager.feature.counterparty.exception.CounterpartyNotFoundException;
import cz.artcollectionmanager.feature.counterparty.mapper.CounterpartyMapper;
import cz.artcollectionmanager.feature.counterparty.model.Counterparty;
import cz.artcollectionmanager.feature.counterparty.model.CounterpartyType;
import cz.artcollectionmanager.feature.counterparty.repository.CounterpartyRepository;
import cz.artcollectionmanager.feature.loan.repository.LoanRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CounterpartyServiceTest {

    @Mock CounterpartyRepository counterpartyRepository;
    @Mock LoanRepository loanRepository;
    @Spy CounterpartyMapper mapper;
    @InjectMocks CounterpartyService service;

    static final UUID TENANT = UUID.randomUUID();
    static final UUID CP_ID = UUID.randomUUID();

    @BeforeEach void setTenant() { TenantContext.set(TENANT); }
    @AfterEach void clearTenant() { TenantContext.clear(); }

    private static Counterparty cp() {
        return Counterparty.builder()
                .id(CP_ID).organizationId(TENANT).name("Galerie")
                .type(CounterpartyType.ORGANIZATION).build();
    }

    @Nested
    @DisplayName("getById")
    class GetById {

        @Test
        void returnsResponse() {
            when(counterpartyRepository.findByIdAndOrganizationId(CP_ID, TENANT)).thenReturn(Optional.of(cp()));

            assertThat(service.getById(CP_ID).name()).isEqualTo("Galerie");
        }

        @Test
        void throwsNotFound_whenWrongTenant() {
            when(counterpartyRepository.findByIdAndOrganizationId(CP_ID, TENANT)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.getById(CP_ID))
                    .isInstanceOf(CounterpartyNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("suggest")
    class Suggest {

        @Test
        void returnsEmpty_whenQueryNull() {
            assertThat(service.suggest(null)).isEmpty();
            verify(counterpartyRepository, never()).suggest(any(), any());
        }

        @Test
        void returnsEmpty_whenQueryBlank() {
            assertThat(service.suggest("   ")).isEmpty();
            verify(counterpartyRepository, never()).suggest(any(), any());
        }

        @Test
        void delegatesToRepo_withStrippedQuery() {
            when(counterpartyRepository.suggest(TENANT, "gal")).thenReturn(List.of());
            service.suggest("  gal  ");
            verify(counterpartyRepository).suggest(TENANT, "gal");
        }
    }

    @Nested
    @DisplayName("create")
    class Create {

        @Test
        void persists_withTrimmedName() {
            ArgumentCaptor<Counterparty> captor = ArgumentCaptor.forClass(Counterparty.class);
            when(counterpartyRepository.save(captor.capture())).thenAnswer(inv -> inv.getArgument(0));

            service.create(new CreateCounterpartyRequest("  Galerie  ", CounterpartyType.ORGANIZATION,
                    "info@example.com", "+420", "note"));

            Counterparty saved = captor.getValue();
            assertThat(saved.getName()).isEqualTo("Galerie");
            assertThat(saved.getOrganizationId()).isEqualTo(TENANT);
            assertThat(saved.getEmail()).isEqualTo("info@example.com");
        }
    }

    @Nested
    @DisplayName("delete")
    class Delete {

        @Test
        void deletesCounterparty_whenNoLoans() {
            Counterparty c = cp();
            when(counterpartyRepository.findByIdAndOrganizationId(CP_ID, TENANT)).thenReturn(Optional.of(c));
            when(loanRepository.existsByCounterpartyId(CP_ID)).thenReturn(false);

            service.delete(CP_ID);

            verify(counterpartyRepository).delete(c);
        }

        @Test
        void throwsCounterpartyHasLoans_whenLoansExist() {
            Counterparty c = cp();
            when(counterpartyRepository.findByIdAndOrganizationId(CP_ID, TENANT)).thenReturn(Optional.of(c));
            when(loanRepository.existsByCounterpartyId(CP_ID)).thenReturn(true);

            assertThatThrownBy(() -> service.delete(CP_ID))
                    .isInstanceOf(CounterpartyHasLoansException.class);
            verify(counterpartyRepository, never()).delete(any());
        }

        @Test
        void throwsNotFound_whenWrongTenant() {
            when(counterpartyRepository.findByIdAndOrganizationId(CP_ID, TENANT)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.delete(CP_ID))
                    .isInstanceOf(CounterpartyNotFoundException.class);
        }
    }
}
