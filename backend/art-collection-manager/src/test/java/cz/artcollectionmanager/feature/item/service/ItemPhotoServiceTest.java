package cz.artcollectionmanager.feature.item.service;

import cz.artcollectionmanager.common.storage.StorageService;
import cz.artcollectionmanager.common.tenant.TenantContext;
import cz.artcollectionmanager.feature.item.dto.ReorderPhotosRequest;
import cz.artcollectionmanager.feature.item.exception.InvalidPhotoException;
import cz.artcollectionmanager.feature.item.exception.ItemNotFoundException;
import cz.artcollectionmanager.feature.item.exception.ItemPhotoNotFoundException;
import cz.artcollectionmanager.feature.item.exception.PhotoTooLargeException;
import cz.artcollectionmanager.feature.item.exception.UnsupportedPhotoTypeException;
import cz.artcollectionmanager.feature.item.mapper.ItemPhotoMapper;
import cz.artcollectionmanager.feature.item.model.Item;
import cz.artcollectionmanager.feature.item.model.ItemPhoto;
import cz.artcollectionmanager.feature.item.repository.ItemPhotoRepository;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ItemPhotoServiceTest {

    @Mock ItemPhotoRepository photoRepository;
    @Mock ItemRepository itemRepository;
    @Mock StorageService storageService;
    @Mock ItemPhotoMapper itemPhotoMapper;
    @InjectMocks ItemPhotoService service;

    static final UUID TENANT = UUID.randomUUID();
    static final UUID ITEM_ID = UUID.randomUUID();
    static final UUID PHOTO_ID = UUID.randomUUID();

    @BeforeEach void setTenant() { TenantContext.set(TENANT); }
    @AfterEach void clearTenant() { TenantContext.clear(); }

    private static Item item() {
        return Item.builder().id(ITEM_ID).organizationId(TENANT).name("Item").build();
    }

    private static ItemPhoto photo(int position) {
        return ItemPhoto.builder()
                .id(UUID.randomUUID())
                .organizationId(TENANT)
                .storageKey("photos/" + ITEM_ID + "/photo")
                .originalName("p.jpg").contentType("image/jpeg").sizeBytes(1024L)
                .position(position).build();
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
        void returnsListOrderedByPosition() {
            when(itemRepository.findByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(Optional.of(item()));
            when(photoRepository.findByItemIdAndOrganizationIdOrderByPosition(ITEM_ID, TENANT))
                    .thenReturn(List.of(photo(0), photo(1)));

            service.getAll(ITEM_ID);

            verify(itemPhotoMapper, times(2)).toResponse(any());
        }
    }

    @Nested
    @DisplayName("getDownloadUrl")
    class GetDownloadUrl {

        @Test
        void delegatesToStorage_withOriginalSuffix() {
            ItemPhoto p = photo(0);
            when(photoRepository.findByIdAndItemIdAndOrganizationId(PHOTO_ID, ITEM_ID, TENANT))
                    .thenReturn(Optional.of(p));
            when(storageService.generatePresignedDownloadUrl(p.getStorageKey() + "/original", "p.jpg"))
                    .thenReturn("https://signed.url");

            assertThat(service.getDownloadUrl(ITEM_ID, PHOTO_ID)).isEqualTo("https://signed.url");
        }

        @Test
        void throwsPhotoNotFound_whenWrongTenantOrItem() {
            when(photoRepository.findByIdAndItemIdAndOrganizationId(PHOTO_ID, ITEM_ID, TENANT))
                    .thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.getDownloadUrl(ITEM_ID, PHOTO_ID))
                    .isInstanceOf(ItemPhotoNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("upload")
    class Upload {

        @Test
        void throwsUnsupportedType_whenFileEmpty() {
            when(itemRepository.findByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(Optional.of(item()));
            MultipartFile empty = new MockMultipartFile("file", "p.jpg", "image/jpeg", new byte[0]);

            assertThatThrownBy(() -> service.upload(ITEM_ID, empty))
                    .isInstanceOf(UnsupportedPhotoTypeException.class);
            verify(photoRepository, never()).save(any());
        }

        @Test
        void throwsUnsupportedType_whenInvalidMime() {
            when(itemRepository.findByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(Optional.of(item()));
            MultipartFile bad = new MockMultipartFile("file", "x.exe", "application/octet-stream", new byte[]{1, 2, 3});

            assertThatThrownBy(() -> service.upload(ITEM_ID, bad))
                    .isInstanceOf(UnsupportedPhotoTypeException.class);
        }

        @Test
        void throwsTooLarge_whenFileExceeds10MB() {
            when(itemRepository.findByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(Optional.of(item()));
            byte[] big = new byte[10 * 1024 * 1024 + 1];
            MultipartFile huge = new MockMultipartFile("file", "p.jpg", "image/jpeg", big);

            assertThatThrownBy(() -> service.upload(ITEM_ID, huge))
                    .isInstanceOf(PhotoTooLargeException.class);
        }

        @Test
        void firstPhoto_getsPositionZero() throws IOException {
            when(itemRepository.findByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(Optional.of(item()));
            when(photoRepository.findMaxPositionByItemId(ITEM_ID)).thenReturn(null);
            ArgumentCaptor<ItemPhoto> captor = ArgumentCaptor.forClass(ItemPhoto.class);
            when(photoRepository.save(captor.capture())).thenAnswer(inv -> {
                ItemPhoto p = inv.getArgument(0);
                p.setId(PHOTO_ID);
                return p;
            });
            MultipartFile valid = new MockMultipartFile("file", "p.jpg", "image/jpeg", new byte[]{1, 2});

            service.upload(ITEM_ID, valid);

            assertThat(captor.getValue().getPosition()).isZero();
        }

        @Test
        void subsequentPhoto_getsMaxPlusOne() throws IOException {
            when(itemRepository.findByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(Optional.of(item()));
            when(photoRepository.findMaxPositionByItemId(ITEM_ID)).thenReturn(2);
            ArgumentCaptor<ItemPhoto> captor = ArgumentCaptor.forClass(ItemPhoto.class);
            when(photoRepository.save(captor.capture())).thenAnswer(inv -> {
                ItemPhoto p = inv.getArgument(0);
                p.setId(PHOTO_ID);
                return p;
            });
            MultipartFile valid = new MockMultipartFile("file", "p.jpg", "image/jpeg", new byte[]{1});

            service.upload(ITEM_ID, valid);

            assertThat(captor.getValue().getPosition()).isEqualTo(3);
        }

        @Test
        void uploadsToS3_andSetsStorageKey() throws IOException {
            when(itemRepository.findByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(Optional.of(item()));
            when(photoRepository.findMaxPositionByItemId(ITEM_ID)).thenReturn(null);
            ArgumentCaptor<ItemPhoto> captor = ArgumentCaptor.forClass(ItemPhoto.class);
            when(photoRepository.save(captor.capture())).thenAnswer(inv -> {
                ItemPhoto p = inv.getArgument(0);
                p.setId(PHOTO_ID);
                return p;
            });
            MultipartFile valid = new MockMultipartFile("file", "p.jpg", "image/jpeg", new byte[]{1, 2});

            service.upload(ITEM_ID, valid);

            verify(storageService).uploadWithVariants(
                    eq("photos/" + ITEM_ID + "/" + PHOTO_ID), any(), eq("image/jpeg"), any());
            assertThat(captor.getValue().getStorageKey()).isEqualTo("photos/" + ITEM_ID + "/" + PHOTO_ID);
        }
    }

    @Nested
    @DisplayName("delete")
    class Delete {

        @Test
        void throwsPhotoNotFound_whenWrongTenant() {
            when(photoRepository.findByIdAndItemIdAndOrganizationId(PHOTO_ID, ITEM_ID, TENANT))
                    .thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.delete(ITEM_ID, PHOTO_ID))
                    .isInstanceOf(ItemPhotoNotFoundException.class);
        }

        @Test
        void deletesFromS3_andReindexesRemaining() {
            ItemPhoto target = photo(1);
            ItemPhoto other = photo(0);
            when(photoRepository.findByIdAndItemIdAndOrganizationId(PHOTO_ID, ITEM_ID, TENANT))
                    .thenReturn(Optional.of(target));
            when(photoRepository.findByItemIdAndOrganizationIdOrderByPosition(ITEM_ID, TENANT))
                    .thenReturn(new ArrayList<>(List.of(other)));

            service.delete(ITEM_ID, PHOTO_ID);

            verify(storageService).deleteWithVariants(eq(target.getStorageKey()), any());
            verify(photoRepository).delete(target);
            verify(photoRepository).flush();
            // Remaining photo reindexed to 0
            assertThat(other.getPosition()).isZero();
        }
    }

    @Nested
    @DisplayName("reorder")
    class Reorder {

        @Test
        void throwsInvalidPhoto_whenIdsCountMismatch() {
            when(itemRepository.findByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(Optional.of(item()));
            when(photoRepository.findByItemIdAndOrganizationIdOrderByPosition(ITEM_ID, TENANT))
                    .thenReturn(List.of(photo(0), photo(1)));

            assertThatThrownBy(() -> service.reorder(ITEM_ID,
                    new ReorderPhotosRequest(List.of(UUID.randomUUID()))))
                    .isInstanceOf(InvalidPhotoException.class);
        }

        @Test
        void throwsInvalidPhoto_whenUnknownIdProvided() {
            ItemPhoto p1 = photo(0);
            when(itemRepository.findByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(Optional.of(item()));
            when(photoRepository.findByItemIdAndOrganizationIdOrderByPosition(ITEM_ID, TENANT))
                    .thenReturn(List.of(p1));

            assertThatThrownBy(() -> service.reorder(ITEM_ID,
                    new ReorderPhotosRequest(List.of(UUID.randomUUID()))))
                    .isInstanceOf(InvalidPhotoException.class);
        }

        @Test
        void reordersByProvidedSequence() {
            ItemPhoto a = photo(0);
            ItemPhoto b = photo(1);
            ItemPhoto c = photo(2);
            when(itemRepository.findByIdAndOrganizationId(ITEM_ID, TENANT)).thenReturn(Optional.of(item()));
            when(photoRepository.findByItemIdAndOrganizationIdOrderByPosition(ITEM_ID, TENANT))
                    .thenReturn(List.of(a, b, c));

            service.reorder(ITEM_ID, new ReorderPhotosRequest(List.of(c.getId(), a.getId(), b.getId())));

            assertThat(c.getPosition()).isZero();
            assertThat(a.getPosition()).isEqualTo(1);
            assertThat(b.getPosition()).isEqualTo(2);
        }
    }
}
