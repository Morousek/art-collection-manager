package cz.artcollectionmanager.feature.creator.mapper;

import cz.artcollectionmanager.feature.creator.dto.CreatorResponse;
import cz.artcollectionmanager.feature.creator.dto.CreatorSuggestResponse;
import cz.artcollectionmanager.feature.creator.dto.ItemCreatorResponse;
import cz.artcollectionmanager.feature.creator.model.Creator;
import cz.artcollectionmanager.feature.creator.model.ItemCreator;
import org.springframework.stereotype.Component;

@Component
public class CreatorMapper {

    public CreatorResponse toResponse(Creator creator) {
        return new CreatorResponse(
                creator.getId(),
                creator.getType(),
                creator.getFirstName(),
                creator.getLastName(),
                creator.getName(),
                creator.getYearFrom(),
                creator.getYearTo(),
                creator.getCountry(),
                creator.getBiography(),
                creator.getCreatedAt(),
                creator.getUpdatedAt()
        );
    }

    public CreatorSuggestResponse toSuggestResponse(Creator creator) {
        return new CreatorSuggestResponse(
                creator.getId(),
                creator.getName(),
                creator.getType()
        );
    }

    public ItemCreatorResponse toItemCreatorResponse(ItemCreator ic) {
        return new ItemCreatorResponse(
                ic.getCreator().getId(),
                ic.getCreator().getName(),
                ic.getCreator().getType(),
                ic.getRole()
        );
    }
}
