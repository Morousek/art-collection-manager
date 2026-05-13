package cz.artcollectionmanager.feature.group.mapper;

import cz.artcollectionmanager.feature.group.dto.GroupResponse;
import cz.artcollectionmanager.feature.group.model.Group;
import org.springframework.stereotype.Component;

@Component
public class GroupMapper {

    public GroupResponse toResponse(Group group, long itemCount) {
        return new GroupResponse(
                group.getId(),
                group.getName(),
                group.getDescription(),
                itemCount,
                group.getCreatedAt(),
                group.getUpdatedAt()
        );
    }
}
