package cz.artcollectionmanager.feature.document.service;

import cz.artcollectionmanager.common.storage.StorageService;
import cz.artcollectionmanager.common.tenant.TenantContext;
import cz.artcollectionmanager.feature.document.exception.DocumentTooLargeException;
import cz.artcollectionmanager.feature.document.exception.ItemDocumentNotFoundException;
import cz.artcollectionmanager.feature.document.exception.UnsupportedDocumentTypeException;
import cz.artcollectionmanager.feature.document.mapper.ItemDocumentMapper;
import cz.artcollectionmanager.feature.document.model.ItemDocument;
import cz.artcollectionmanager.feature.document.repository.ItemDocumentRepository;
import cz.artcollectionmanager.feature.item.exception.ItemNotFoundException;
import cz.artcollectionmanager.feature.item.model.Item;
import cz.artcollectionmanager.feature.item.repository.ItemRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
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
class ItemDocumentServiceTest {

    @Mock ItemDocumentRepository documentRepository;
    @Mock ItemRepository itemRepository;
    @Mock StorageService storageService;
    @Mock ItemDocumentMapper itemDocumentMapper;
    @InjectMocks ItemDocumentService service;

    static final UUID TENANT = UUID.randomUUID();
    static final UUID ITEM_ID = UUID.randomUUID();
    static final UUID DOC_ID = UUID.randomUUID();

    @BeforeEach void setTenant() { TenantContext.set(TENANT); }
    @AfterEach void clearTenant() { TenantContext.clear(); }

    private static Item item() {
        return Item.builder().id(ITEM_ID).organizationId(TENANT).name("Item").build();
    }

    @Nested
    @DisplayName("getAll")
    class GetAll {

        @Test
        void throwsItemNotFound_whenWrongTenant() {
            when(itemRepository.findByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.getAll(ITEM_ID))
                    .isInstanceOf(ItemNotFoundException.class);
        }

        @Test
        void returnsListFromRepo_orderedByCreatedAt() {
            when(itemRepository.findByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(Optional.of(item()));
            when(documentRepository.findByItemIdAndOrganizationIdOrderByCreatedAtDesc(ITEM_ID, TENANT))
                    .thenReturn(List.of());

            assertThat(service.getAll(ITEM_ID)).isEmpty();
        }
    }

    @Nested
    @DisplayName("upload")
    class Upload {

        @Test
        void throwsUnsupported_forEmptyFile() {
            when(itemRepository.findByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(Optional.of(item()));
            MultipartFile empty = new MockMultipartFile("file", "doc.pdf", "application/pdf", new byte[0]);

            assertThatThrownBy(() -> service.upload(ITEM_ID, empty, "Title", null))
                    .isInstanceOf(UnsupportedDocumentTypeException.class);
        }

        @Test
        void throwsUnsupported_forInvalidMime() {
            when(itemRepository.findByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(Optional.of(item()));
            MultipartFile bad = new MockMultipartFile("file", "x.exe", "application/octet-stream", new byte[]{1});

            assertThatThrownBy(() -> service.upload(ITEM_ID, bad, "Title", null))
                    .isInstanceOf(UnsupportedDocumentTypeException.class);
        }

        @Test
        void throwsTooLarge_whenFileExceeds25MB() {
            when(itemRepository.findByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(Optional.of(item()));
            byte[] big = new byte[25 * 1024 * 1024 + 1];
            MultipartFile huge = new MockMultipartFile("file", "doc.pdf", "application/pdf", big);

            assertThatThrownBy(() -> service.upload(ITEM_ID, huge, "Title", null))
                    .isInstanceOf(DocumentTooLargeException.class);
        }

        @Test
        void acceptsAllSupportedMimeTypes() throws IOException {
            when(itemRepository.findByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(Optional.of(item()));
            ArgumentCaptor<ItemDocument> captor = ArgumentCaptor.forClass(ItemDocument.class);
            when(documentRepository.save(captor.capture())).thenAnswer(inv -> {
                ItemDocument d = inv.getArgument(0);
                d.setId(DOC_ID);
                return d;
            });

            for (String mime : List.of("application/pdf", "application/msword",
                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                    "image/jpeg", "image/png")) {
                service.upload(ITEM_ID, new MockMultipartFile("file", "f", mime, new byte[]{1}),
                        "Title", null);
            }

            verify(documentRepository, org.mockito.Mockito.times(5)).save(any());
        }

        @Test
        void persistsDocument_setsStorageKey_afterS3Upload() throws IOException {
            when(itemRepository.findByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(Optional.of(item()));
            ArgumentCaptor<ItemDocument> captor = ArgumentCaptor.forClass(ItemDocument.class);
            when(documentRepository.save(captor.capture())).thenAnswer(inv -> {
                ItemDocument d = inv.getArgument(0);
                d.setId(DOC_ID);
                return d;
            });
            MultipartFile pdf = new MockMultipartFile("file", "doc.pdf", "application/pdf", new byte[]{1, 2});

            service.upload(ITEM_ID, pdf, "Faktura", "poznámka");

            ItemDocument saved = captor.getValue();
            assertThat(saved.getTitle()).isEqualTo("Faktura");
            assertThat(saved.getNote()).isEqualTo("poznámka");
            assertThat(saved.getMimeType()).isEqualTo("application/pdf");
            assertThat(saved.getStorageKey()).isEqualTo("documents/" + ITEM_ID + "/" + DOC_ID);
            verify(storageService).uploadFile(eq("documents/" + ITEM_ID + "/" + DOC_ID),
                    any(), eq("application/pdf"), eq("doc.pdf"));
        }
    }

    @Nested
    @DisplayName("delete")
    class Delete {

        @Test
        void throwsDocumentNotFound_whenWrongTenant() {
            when(documentRepository.findByIdAndItemIdAndOrganizationId(DOC_ID, ITEM_ID, TENANT))
                    .thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.delete(ITEM_ID, DOC_ID))
                    .isInstanceOf(ItemDocumentNotFoundException.class);
        }

        @Test
        void deletesFromS3_andDb() {
            ItemDocument doc = ItemDocument.builder()
                    .id(DOC_ID).organizationId(TENANT).title("T").fileName("f")
                    .mimeType("application/pdf").fileSize(1L)
                    .storageKey("documents/" + ITEM_ID + "/" + DOC_ID).build();
            when(documentRepository.findByIdAndItemIdAndOrganizationId(DOC_ID, ITEM_ID, TENANT))
                    .thenReturn(Optional.of(doc));

            service.delete(ITEM_ID, DOC_ID);

            verify(storageService).deleteFile(doc.getStorageKey());
            verify(documentRepository).delete(doc);
        }
    }
}
