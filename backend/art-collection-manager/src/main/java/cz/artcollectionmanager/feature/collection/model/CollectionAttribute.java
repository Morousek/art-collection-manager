package cz.artcollectionmanager.feature.collection.model;

import cz.artcollectionmanager.common.audit.AuditableEntity;
import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table(
    name = "collection_attribute",
    uniqueConstraints = @UniqueConstraint(columnNames = {"collection_id", "key"})
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CollectionAttribute extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "collection_id", nullable = false)
    private Collection collection;

    @Column(nullable = false)
    private String name;

    // Stable slug used as the JSONB key in item custom values.
    // Derived from name at creation and never changed — renaming the attribute only updates `name`.
    @Column(nullable = false)
    private String key;

    // Immutable after creation — changing it would corrupt existing JSONB values stored in items.
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AttributeDataType dataType;

    @Column(nullable = false)
    @Builder.Default
    private boolean required = false;

    @Column(nullable = false)
    @Builder.Default
    private int position = 0;
}
