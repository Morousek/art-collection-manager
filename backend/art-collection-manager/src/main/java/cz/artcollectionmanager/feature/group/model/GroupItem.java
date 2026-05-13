package cz.artcollectionmanager.feature.group.model;

import cz.artcollectionmanager.common.audit.AuditableEntity;
import cz.artcollectionmanager.feature.item.model.Item;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

@Entity
@Table(name = "item_group_member")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class GroupItem extends AuditableEntity {

    @EmbeddedId
    private GroupItemId id;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("groupId")
    @JoinColumn(name = "group_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Group group;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("itemId")
    @JoinColumn(name = "item_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Item item;
}
