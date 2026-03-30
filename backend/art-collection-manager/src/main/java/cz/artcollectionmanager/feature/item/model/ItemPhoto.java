package cz.artcollectionmanager.feature.item.model;

import cz.artcollectionmanager.common.audit.AuditableEntity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.hibernate.type.SqlTypes;

import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "item_photo")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ItemPhoto extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "item_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Item item;

    @Column(nullable = false)
    private UUID organizationId;

    /** S3 base key, e.g. "photos/{itemId}/{photoId}" — variant paths are derived from this. */
    @Column
    private String storageKey;

    @Column(nullable = false)
    private String originalName;

    @Column(nullable = false)
    private String contentType;

    @Column(nullable = false)
    private long sizeBytes;

    /** Display order within the item's photo gallery. */
    @Column(nullable = false)
    private int position;

    /**
     * Public URLs for each variant, stored as JSONB.
     * Keys correspond to PhotoVariant.key values plus "original".
     * Example: {"original": "https://...", "thumb": "https://...", "md": "...", "lg": "..."}
     */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, String> variants;
}
