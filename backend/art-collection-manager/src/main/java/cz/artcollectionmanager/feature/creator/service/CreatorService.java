package cz.artcollectionmanager.feature.creator.service;

import cz.artcollectionmanager.common.tenant.TenantContext;
import cz.artcollectionmanager.common.dto.PageResponse;
import cz.artcollectionmanager.feature.creator.dto.*;
import cz.artcollectionmanager.feature.creator.exception.CreatorNotFoundException;
import cz.artcollectionmanager.feature.creator.mapper.CreatorMapper;
import cz.artcollectionmanager.feature.creator.model.Creator;
import cz.artcollectionmanager.feature.creator.model.CreatorType;
import cz.artcollectionmanager.feature.creator.repository.CreatorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Manages creators (authors/organizations).
 * All operations are scoped to the current tenant via {@link TenantContext}.
 */
@Service
@RequiredArgsConstructor
public class CreatorService {

    private final CreatorRepository creatorRepository;
    private final CreatorMapper creatorMapper;

    // ── Queries ───────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public PageResponse<CreatorResponse> getAll(String query, Pageable pageable) {
        UUID orgId = TenantContext.get();
        Page<Creator> page = (query != null && !query.isBlank())
                ? creatorRepository.search(orgId, query.strip(), PageRequest.of(pageable.getPageNumber(), pageable.getPageSize()))
                : creatorRepository.findByOrganizationId(orgId, pageable);
        return PageResponse.of(page.map(creatorMapper::toResponse));
    }

    @Transactional(readOnly = true)
    public List<CreatorSuggestResponse> suggest(String query) {
        if (query == null || query.isBlank()) return List.of();
        UUID orgId = TenantContext.get();
        return creatorRepository.suggest(orgId, query.strip()).stream()
                .map(creatorMapper::toSuggestResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public CreatorResponse getById(UUID id) {
        return creatorMapper.toResponse(findCreator(id));
    }

    // ── Commands ──────────────────────────────────────────────────────────────

    @Transactional
    public CreatorResponse create(CreateCreatorRequest request) {
        String name = buildDisplayName(request.type(), request.firstName(), request.lastName(), request.name());
        boolean isIndividual = request.type() == CreatorType.INDIVIDUAL;
        Creator creator = Creator.builder()
                .organizationId(TenantContext.get())
                .type(request.type())
                .firstName(isIndividual ? request.firstName() : null)
                .lastName(isIndividual ? request.lastName() : null)
                .name(name)
                .yearFrom(request.yearFrom())
                .yearTo(request.yearTo())
                .country(request.country())
                .biography(request.biography())
                .build();

        return creatorMapper.toResponse(creatorRepository.save(creator));
    }

    @Transactional
    public CreatorResponse update(UUID id, UpdateCreatorRequest request) {
        Creator creator = findCreator(id);

        boolean isIndividual = request.type() == CreatorType.INDIVIDUAL;
        creator.setType(request.type());
        creator.setFirstName(isIndividual ? request.firstName() : null);
        creator.setLastName(isIndividual ? request.lastName() : null);
        creator.setName(buildDisplayName(request.type(), request.firstName(), request.lastName(), request.name()));
        creator.setYearFrom(request.yearFrom());
        creator.setYearTo(request.yearTo());
        creator.setCountry(request.country());
        creator.setBiography(request.biography());

        return creatorMapper.toResponse(creatorRepository.save(creator));
    }

    @Transactional
    public void delete(UUID id) {
        creatorRepository.delete(findCreator(id));
    }

    // ── Private ───────────────────────────────────────────────────────────────

    private Creator findCreator(UUID id) {
        return creatorRepository.findByIdAndOrganizationId(id, TenantContext.get())
                .orElseThrow(CreatorNotFoundException::new);
    }

    /**
     * Builds a display name used for search and display.
     * For INDIVIDUAL: "LastName, FirstName" (or just lastName if firstName is missing).
     * For ORGANIZATION: uses the name field directly.
     */
    private String buildDisplayName(CreatorType type, String firstName, String lastName, String name) {
        if (type == CreatorType.INDIVIDUAL) {
            String last = lastName != null ? lastName.strip() : "";
            String first = firstName != null ? firstName.strip() : "";
            return first.isEmpty() ? last : last + ", " + first;
        }
        return name != null ? name.strip() : "";
    }
}
