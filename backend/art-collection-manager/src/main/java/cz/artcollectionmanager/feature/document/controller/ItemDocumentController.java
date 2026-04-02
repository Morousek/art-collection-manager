package cz.artcollectionmanager.feature.document.controller;

import cz.artcollectionmanager.feature.document.dto.ItemDocumentResponse;
import cz.artcollectionmanager.feature.document.service.ItemDocumentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

/**
 * REST endpoints for item document management.
 * Tenant isolation is enforced at the service layer via {@link cz.artcollectionmanager.common.tenant.TenantContext}.
 */
@Tag(name = "Item Documents")
@RestController
@RequiredArgsConstructor
public class ItemDocumentController {

    private final ItemDocumentService documentService;

    @Operation(summary = "List all documents for an item.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Documents returned."),
            @ApiResponse(responseCode = "404", description = "Item not found.")
    })
    @GetMapping("/items/{itemId}/documents")
    public List<ItemDocumentResponse> getAll(
            @Parameter(description = "Item ID.") @PathVariable UUID itemId) {
        return documentService.getAll(itemId);
    }

    @Operation(summary = "Upload a document for an item.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Document uploaded."),
            @ApiResponse(responseCode = "400", description = "Unsupported file type (UNSUPPORTED_DOCUMENT_TYPE) or file too large (DOCUMENT_TOO_LARGE / FILE_TOO_LARGE)."),
            @ApiResponse(responseCode = "404", description = "Item not found.")
    })
    @PostMapping(value = "/items/{itemId}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ItemDocumentResponse upload(
            @Parameter(description = "Item ID.") @PathVariable UUID itemId,
            @RequestPart("file") MultipartFile file,
            @RequestPart("title") String title,
            @RequestPart(value = "note", required = false) String note) throws IOException {
        return documentService.upload(itemId, file, title, note);
    }

    @Operation(summary = "Delete a document.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Document deleted."),
            @ApiResponse(responseCode = "404", description = "Document not found.")
    })
    @DeleteMapping("/items/{itemId}/documents/{documentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @Parameter(description = "Item ID.") @PathVariable UUID itemId,
            @Parameter(description = "Document ID.") @PathVariable UUID documentId) {
        documentService.delete(itemId, documentId);
    }
}
