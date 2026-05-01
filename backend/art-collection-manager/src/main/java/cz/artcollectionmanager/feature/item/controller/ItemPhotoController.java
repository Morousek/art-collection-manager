package cz.artcollectionmanager.feature.item.controller;

import cz.artcollectionmanager.feature.item.dto.ItemPhotoResponse;
import cz.artcollectionmanager.feature.item.dto.ReorderPhotosRequest;
import cz.artcollectionmanager.feature.item.service.ItemPhotoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

/**
 * REST endpoints for item photo management.
 * Tenant isolation is enforced at the service layer via {@link cz.artcollectionmanager.common.tenant.TenantContext}.
 */
@Tag(name = "Item Photos")
@RestController
@RequiredArgsConstructor
public class ItemPhotoController {

    private final ItemPhotoService photoService;

    @Operation(summary = "List all photos for an item.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Photos returned."),
            @ApiResponse(responseCode = "404", description = "Item not found.")
    })
    @GetMapping("/items/{itemId}/photos")
    public List<ItemPhotoResponse> getAll(
            @Parameter(description = "Item ID.") @PathVariable UUID itemId) {
        return photoService.getAll(itemId);
    }

    @Operation(summary = "Upload a photo for an item.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Photo uploaded."),
            @ApiResponse(responseCode = "400", description = "Unsupported file type (UNSUPPORTED_PHOTO_TYPE) or file too large (PHOTO_TOO_LARGE / FILE_TOO_LARGE)."),
            @ApiResponse(responseCode = "404", description = "Item not found.")
    })
    @PostMapping(value = "/items/{itemId}/photos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ItemPhotoResponse upload(
            @Parameter(description = "Item ID.") @PathVariable UUID itemId,
            @RequestPart("file") MultipartFile file) throws IOException {
        return photoService.upload(itemId, file);
    }

    @Operation(summary = "Delete a photo.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Photo deleted."),
            @ApiResponse(responseCode = "404", description = "Photo not found.")
    })
    @DeleteMapping("/items/{itemId}/photos/{photoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @Parameter(description = "Item ID.") @PathVariable UUID itemId,
            @Parameter(description = "Photo ID.") @PathVariable UUID photoId) {
        photoService.delete(itemId, photoId);
    }

    @Operation(summary = "Get a presigned download URL for the original photo file.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Download URL returned."),
            @ApiResponse(responseCode = "404", description = "Photo not found.")
    })
    @GetMapping("/items/{itemId}/photos/{photoId}/download")
    public String getDownloadUrl(
            @Parameter(description = "Item ID.") @PathVariable UUID itemId,
            @Parameter(description = "Photo ID.") @PathVariable UUID photoId) {
        return photoService.getDownloadUrl(itemId, photoId);
    }

    @Operation(summary = "Reorder photos for an item.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Photos reordered."),
            @ApiResponse(responseCode = "400", description = "Provided photo IDs do not match the item's photos (INVALID_PHOTO)."),
            @ApiResponse(responseCode = "404", description = "Item not found.")
    })
    @PatchMapping("/items/{itemId}/photos/reorder")
    public List<ItemPhotoResponse> reorder(
            @Parameter(description = "Item ID.") @PathVariable UUID itemId,
            @Valid @RequestBody ReorderPhotosRequest request) {
        return photoService.reorder(itemId, request);
    }
}
