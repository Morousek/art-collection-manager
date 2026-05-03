package cz.artcollectionmanager.feature.document.service;

import cz.artcollectionmanager.common.storage.StorageService;
import cz.artcollectionmanager.common.storage.StorageCleanupScheduler;
import cz.artcollectionmanager.common.tenant.TenantContext;
import cz.artcollectionmanager.feature.document.dto.ItemDocumentResponse;
import cz.artcollectionmanager.feature.document.exception.DocumentTooLargeException;
import cz.artcollectionmanager.feature.document.exception.ItemDocumentNotFoundException;
import cz.artcollectionmanager.feature.document.exception.UnsupportedDocumentTypeException;
import cz.artcollectionmanager.feature.document.mapper.ItemDocumentMapper;
import cz.artcollectionmanager.feature.document.model.ItemDocument;
import cz.artcollectionmanager.feature.document.repository.ItemDocumentRepository;
import cz.artcollectionmanager.feature.item.exception.ItemNotFoundException;
import cz.artcollectionmanager.feature.item.repository.ItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ItemDocumentService {

    private static final Set<String> ALLOWED_MIME_TYPES = Set.of(
            "application/pdf",
            "application/msword",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "image/jpeg",
            "image/png"
    );
    private static final long MAX_FILE_SIZE_BYTES = 25L * 1024 * 1024; // 25 MB

    private final ItemDocumentRepository documentRepository;
    private final ItemRepository itemRepository;
    private final StorageService storageService;
    private final ItemDocumentMapper itemDocumentMapper;

    // ── Queries ───────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<ItemDocumentResponse> getAll(UUID itemId) {
        UUID orgId = TenantContext.get();
        validateItemExists(itemId, orgId);
        return documentRepository.findByItemIdAndOrganizationIdOrderByCreatedAtDesc(itemId, orgId)
                .stream().map(itemDocumentMapper::toResponse).toList();
    }

    // ── Commands ──────────────────────────────────────────────────────────────

    @Transactional
    public ItemDocumentResponse upload(UUID itemId, MultipartFile file, String title, String note) throws IOException {
        UUID orgId = TenantContext.get();
        var item = validateItemExists(itemId, orgId);
        validateFile(file);

        // Save entity first to get generated UUID for the S3 key
        ItemDocument document = documentRepository.save(ItemDocument.builder()
                .item(item)
                .organizationId(orgId)
                .title(title)
                .fileName(file.getOriginalFilename())
                .fileSize(file.getSize())
                .mimeType(file.getContentType())
                .note(note)
                .build());

        String key = "documents/%s/%s".formatted(itemId, document.getId());
        storageService.uploadFile(key, file.getInputStream(), file.getContentType(), file.getOriginalFilename());

        // Update managed entity — dirty checking produces a single UPDATE on commit
        document.setStorageKey(key);

        return itemDocumentMapper.toResponse(document);
    }

    @Transactional
    public void delete(UUID itemId, UUID documentId) {
        UUID orgId = TenantContext.get();
        ItemDocument document = documentRepository
                .findByIdAndItemIdAndOrganizationId(documentId, itemId, orgId)
                .orElseThrow(ItemDocumentNotFoundException::new);

        String storageKey = document.getStorageKey();
        documentRepository.delete(document);
        if (storageKey != null) {
            StorageCleanupScheduler.afterCommit(() -> storageService.deleteFile(storageKey));
        }
    }

    // ── Private ───────────────────────────────────────────────────────────────

    private cz.artcollectionmanager.feature.item.model.Item validateItemExists(UUID itemId, UUID orgId) {
        return itemRepository.findByIdAndOrganizationId(itemId, orgId)
                .orElseThrow(ItemNotFoundException::new);
    }

    private void validateFile(MultipartFile file) {
        if (file.isEmpty() || !ALLOWED_MIME_TYPES.contains(file.getContentType())) {
            throw new UnsupportedDocumentTypeException();
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new DocumentTooLargeException();
        }
    }
}
