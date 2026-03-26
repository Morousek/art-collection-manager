package cz.artcollectionmanager.feature.group.controller;

import cz.artcollectionmanager.common.dto.PageResponse;
import cz.artcollectionmanager.feature.group.dto.*;
import cz.artcollectionmanager.feature.group.service.GroupService;
import cz.artcollectionmanager.feature.item.dto.ItemListItemResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * REST endpoints for item group management.
 * Tenant isolation is enforced at the service layer via {@link cz.artcollectionmanager.common.tenant.TenantContext}.
 */
@Tag(name = "Groups")
@RestController
@RequiredArgsConstructor
public class GroupController {

    private final GroupService groupService;

    // ── Groups ────────────────────────────────────────────────────────────────

    @Operation(summary = "List all groups for the current organization.")
    @GetMapping("/groups")
    public PageResponse<GroupResponse> getAll(
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return groupService.getAll(pageable);
    }

    @Operation(summary = "Get a group by ID.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Group found."),
            @ApiResponse(responseCode = "404", description = "Group not found.")
    })
    @GetMapping("/groups/{id}")
    public GroupResponse getById(
            @Parameter(description = "Group ID.") @PathVariable UUID id) {
        return groupService.getById(id);
    }

    @Operation(summary = "Create a new group.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Group created."),
            @ApiResponse(responseCode = "400", description = "Validation error.")
    })
    @PostMapping("/groups")
    @ResponseStatus(HttpStatus.CREATED)
    public GroupResponse create(@Valid @RequestBody CreateGroupRequest request) {
        return groupService.create(request);
    }

    @Operation(summary = "Update a group.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Group updated."),
            @ApiResponse(responseCode = "400", description = "Validation error."),
            @ApiResponse(responseCode = "404", description = "Group not found.")
    })
    @PutMapping("/groups/{id}")
    public GroupResponse update(
            @Parameter(description = "Group ID.") @PathVariable UUID id,
            @Valid @RequestBody UpdateGroupRequest request) {
        return groupService.update(id, request);
    }

    @Operation(summary = "Delete a group.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Group deleted."),
            @ApiResponse(responseCode = "404", description = "Group not found.")
    })
    @DeleteMapping("/groups/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @Parameter(description = "Group ID.") @PathVariable UUID id) {
        groupService.delete(id);
    }

    // ── Group items ───────────────────────────────────────────────────────────

    @Operation(summary = "List items in a group.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Items returned."),
            @ApiResponse(responseCode = "404", description = "Group not found.")
    })
    @GetMapping("/groups/{id}/items")
    public PageResponse<ItemListItemResponse> getItems(
            @Parameter(description = "Group ID.") @PathVariable UUID id,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return groupService.getItems(id, pageable);
    }

    @Operation(summary = "Add an item to a group.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Item added."),
            @ApiResponse(responseCode = "404", description = "Group or item not found."),
            @ApiResponse(responseCode = "409", description = "Item is already in this group.")
    })
    @PostMapping("/groups/{id}/items")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void addItem(
            @Parameter(description = "Group ID.") @PathVariable UUID id,
            @Valid @RequestBody AddItemToGroupRequest request) {
        groupService.addItem(id, request);
    }

    @Operation(summary = "Remove an item from a group.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Item removed."),
            @ApiResponse(responseCode = "404", description = "Group not found.")
    })
    @DeleteMapping("/groups/{id}/items/{itemId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeItem(
            @Parameter(description = "Group ID.") @PathVariable UUID id,
            @Parameter(description = "Item ID.") @PathVariable UUID itemId) {
        groupService.removeItem(id, itemId);
    }
}
