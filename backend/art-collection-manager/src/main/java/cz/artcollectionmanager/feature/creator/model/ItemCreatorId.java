package cz.artcollectionmanager.feature.creator.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.*;

import java.io.Serializable;
import java.util.UUID;

@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class ItemCreatorId implements Serializable {

    @Column(name = "item_id", nullable = false)
    private UUID itemId;

    @Column(name = "creator_id", nullable = false)
    private UUID creatorId;
}
