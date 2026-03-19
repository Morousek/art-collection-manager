package cz.artcollectionmanager.feature.item.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Defines the generated variants for each uploaded item photo.
 * Variants are stored under a "variants/" prefix within the photo's base key:
 *
 *   photos/{itemId}/{photoId}/original
 *   photos/{itemId}/{photoId}/variants/thumb
 *   photos/{itemId}/{photoId}/variants/md
 *   photos/{itemId}/{photoId}/variants/lg
 */
@Getter
@RequiredArgsConstructor
public enum PhotoVariant {
    THUMB("thumb", 300),
    MD("md", 800),
    LG("lg", 1600);

    /** Key suffix used in S3 path and as JSON field name in responses. */
    private final String key;

    /** Maximum dimension (width or height) in pixels — aspect ratio is preserved. */
    private final int maxDimension;
}
