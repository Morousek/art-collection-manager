package cz.artcollectionmanager.feature.creator.service;

import cz.artcollectionmanager.common.dto.PageResponse;
import cz.artcollectionmanager.common.tenant.TenantContext;
import cz.artcollectionmanager.feature.creator.dto.CreateCreatorRequest;
import cz.artcollectionmanager.feature.creator.dto.CreatorResponse;
import cz.artcollectionmanager.feature.creator.dto.UpdateCreatorRequest;
import cz.artcollectionmanager.feature.creator.exception.CreatorNotFoundException;
import cz.artcollectionmanager.feature.creator.mapper.CreatorMapper;
import cz.artcollectionmanager.feature.creator.model.Creator;
import cz.artcollectionmanager.feature.creator.model.CreatorType;
import cz.artcollectionmanager.feature.creator.repository.CreatorRepository;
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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CreatorServiceTest {

    @Mock CreatorRepository creatorRepository;
    @Spy CreatorMapper mapper;
    @InjectMocks CreatorService service;

    static final UUID TENANT = UUID.randomUUID();
    static final UUID CREATOR_ID = UUID.randomUUID();

    @BeforeEach void setTenant() { TenantContext.set(TENANT); }
    @AfterEach void clearTenant() { TenantContext.clear(); }

    private static Creator creator(CreatorType type, String first, String last, String name) {
        return Creator.builder()
                .id(CREATOR_ID)
                .organizationId(TENANT)
                .type(type)
                .firstName(first)
                .lastName(last)
                .name(name)
                .build();
    }

    @Nested
    @DisplayName("getAll")
    class GetAll {

        @Test
        void usesFindAll_whenQueryNull() {
            Pageable pageable = PageRequest.of(0, 20);
            when(creatorRepository.findByOrganizationId(TENANT, pageable)).thenReturn(Page.empty(pageable));

            PageResponse<CreatorResponse> result = service.getAll(null, pageable);

            assertThat(result.content()).isEmpty();
            verify(creatorRepository, never()).search(any(), any(), any());
        }

        @Test
        void usesFindAll_whenQueryBlank() {
            Pageable pageable = PageRequest.of(0, 20);
            when(creatorRepository.findByOrganizationId(TENANT, pageable)).thenReturn(Page.empty(pageable));

            service.getAll("   ", pageable);

            verify(creatorRepository).findByOrganizationId(TENANT, pageable);
            verify(creatorRepository, never()).search(any(), any(), any());
        }

        @Test
        void usesSearch_whenQueryProvided() {
            Pageable pageable = PageRequest.of(0, 20);
            when(creatorRepository.search(eq(TENANT), eq("picasso"), eq(pageable))).thenReturn(Page.empty(pageable));

            service.getAll("  picasso  ", pageable);

            verify(creatorRepository).search(TENANT, "picasso", pageable);
        }

        @Test
        void stripsSort_whenUsingNativeSearchQuery() {
            Pageable sortedPageable = PageRequest.of(1, 20, Sort.by("name").ascending());
            Pageable unsortedPageable = PageRequest.of(1, 20);
            when(creatorRepository.search(eq(TENANT), eq("picasso"), eq(unsortedPageable)))
                    .thenReturn(Page.empty(unsortedPageable));

            service.getAll("picasso", sortedPageable);

            verify(creatorRepository).search(TENANT, "picasso", unsortedPageable);
            verify(creatorRepository, never()).search(TENANT, "picasso", sortedPageable);
        }
    }

    @Nested
    @DisplayName("suggest")
    class Suggest {

        @Test
        void returnsEmpty_whenQueryNull() {
            assertThat(service.suggest(null)).isEmpty();
            verify(creatorRepository, never()).suggest(any(), any());
        }

        @Test
        void returnsEmpty_whenQueryBlank() {
            assertThat(service.suggest("   ")).isEmpty();
            verify(creatorRepository, never()).suggest(any(), any());
        }

        @Test
        void delegatesToRepo_withStrippedQuery() {
            when(creatorRepository.suggest(TENANT, "pic")).thenReturn(List.of());

            service.suggest("  pic  ");

            verify(creatorRepository).suggest(TENANT, "pic");
        }
    }

    @Nested
    @DisplayName("getById")
    class GetById {

        @Test
        void returnsResponse() {
            when(creatorRepository.findByIdAndOrganizationId(CREATOR_ID, TENANT))
                    .thenReturn(Optional.of(creator(CreatorType.INDIVIDUAL, "Pablo", "Picasso", "Picasso, Pablo")));

            CreatorResponse response = service.getById(CREATOR_ID);

            assertThat(response.name()).isEqualTo("Picasso, Pablo");
        }

        @Test
        void throwsNotFound_whenWrongTenant() {
            when(creatorRepository.findByIdAndOrganizationId(CREATOR_ID, TENANT)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.getById(CREATOR_ID))
                    .isInstanceOf(CreatorNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("create")
    class Create {

        @Test
        void createsIndividual_withDisplayName_lastCommaFirst() {
            ArgumentCaptor<Creator> captor = ArgumentCaptor.forClass(Creator.class);
            when(creatorRepository.save(captor.capture())).thenAnswer(inv -> inv.getArgument(0));

            service.create(new CreateCreatorRequest(CreatorType.INDIVIDUAL,
                    "Pablo", "Picasso", null, null, null, null, null));

            Creator saved = captor.getValue();
            assertThat(saved.getName()).isEqualTo("Picasso, Pablo");
            assertThat(saved.getFirstName()).isEqualTo("Pablo");
            assertThat(saved.getLastName()).isEqualTo("Picasso");
            assertThat(saved.getOrganizationId()).isEqualTo(TENANT);
        }

        @Test
        void createsIndividual_withOnlyLastName() {
            ArgumentCaptor<Creator> captor = ArgumentCaptor.forClass(Creator.class);
            when(creatorRepository.save(captor.capture())).thenAnswer(inv -> inv.getArgument(0));

            service.create(new CreateCreatorRequest(CreatorType.INDIVIDUAL,
                    null, "Banksy", null, null, null, null, null));

            assertThat(captor.getValue().getName()).isEqualTo("Banksy");
        }

        @Test
        void createsIndividual_trimsWhitespace_inDisplayName() {
            ArgumentCaptor<Creator> captor = ArgumentCaptor.forClass(Creator.class);
            when(creatorRepository.save(captor.capture())).thenAnswer(inv -> inv.getArgument(0));

            service.create(new CreateCreatorRequest(CreatorType.INDIVIDUAL,
                    "  Pablo  ", "  Picasso  ", null, null, null, null, null));

            assertThat(captor.getValue().getName()).isEqualTo("Picasso, Pablo");
        }

        @Test
        void createsOrganization_usesNameField_andNullsFirstLast() {
            ArgumentCaptor<Creator> captor = ArgumentCaptor.forClass(Creator.class);
            when(creatorRepository.save(captor.capture())).thenAnswer(inv -> inv.getArgument(0));

            service.create(new CreateCreatorRequest(CreatorType.ORGANIZATION,
                    "ignored", "ignored", "Národní galerie", null, null, null, null));

            Creator saved = captor.getValue();
            assertThat(saved.getName()).isEqualTo("Národní galerie");
            assertThat(saved.getFirstName()).isNull();
            assertThat(saved.getLastName()).isNull();
        }
    }

    @Nested
    @DisplayName("update")
    class Update {

        @Test
        void switchesIndividualToOrganization_nullsFirstLast_setsName() {
            Creator existing = creator(CreatorType.INDIVIDUAL, "Pablo", "Picasso", "Picasso, Pablo");
            when(creatorRepository.findByIdAndOrganizationId(CREATOR_ID, TENANT)).thenReturn(Optional.of(existing));
            when(creatorRepository.save(existing)).thenReturn(existing);

            service.update(CREATOR_ID, new UpdateCreatorRequest(CreatorType.ORGANIZATION,
                    null, null, "Galerie X", null, null, null, null));

            assertThat(existing.getType()).isEqualTo(CreatorType.ORGANIZATION);
            assertThat(existing.getFirstName()).isNull();
            assertThat(existing.getLastName()).isNull();
            assertThat(existing.getName()).isEqualTo("Galerie X");
        }

        @Test
        void switchesOrganizationToIndividual_setsFirstLast_recomputesDisplayName() {
            Creator existing = creator(CreatorType.ORGANIZATION, null, null, "Old Org");
            when(creatorRepository.findByIdAndOrganizationId(CREATOR_ID, TENANT)).thenReturn(Optional.of(existing));
            when(creatorRepository.save(existing)).thenReturn(existing);

            service.update(CREATOR_ID, new UpdateCreatorRequest(CreatorType.INDIVIDUAL,
                    "Vincent", "van Gogh", null, null, null, null, null));

            assertThat(existing.getType()).isEqualTo(CreatorType.INDIVIDUAL);
            assertThat(existing.getFirstName()).isEqualTo("Vincent");
            assertThat(existing.getLastName()).isEqualTo("van Gogh");
            assertThat(existing.getName()).isEqualTo("van Gogh, Vincent");
        }

        @Test
        void throwsNotFound_whenWrongTenant() {
            when(creatorRepository.findByIdAndOrganizationId(CREATOR_ID, TENANT)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.update(CREATOR_ID, new UpdateCreatorRequest(
                    CreatorType.INDIVIDUAL, "X", "Y", null, null, null, null, null)))
                    .isInstanceOf(CreatorNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("delete")
    class Delete {

        @Test
        void deletesCreator() {
            Creator c = creator(CreatorType.INDIVIDUAL, "X", "Y", "Y, X");
            when(creatorRepository.findByIdAndOrganizationId(CREATOR_ID, TENANT)).thenReturn(Optional.of(c));

            service.delete(CREATOR_ID);

            verify(creatorRepository).delete(c);
        }

        @Test
        void throwsNotFound_whenWrongTenant() {
            when(creatorRepository.findByIdAndOrganizationId(CREATOR_ID, TENANT)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.delete(CREATOR_ID))
                    .isInstanceOf(CreatorNotFoundException.class);
        }
    }
}
