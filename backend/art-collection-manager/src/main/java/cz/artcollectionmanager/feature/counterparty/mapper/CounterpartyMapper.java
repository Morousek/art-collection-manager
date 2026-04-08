package cz.artcollectionmanager.feature.counterparty.mapper;

import cz.artcollectionmanager.feature.counterparty.dto.CounterpartyResponse;
import cz.artcollectionmanager.feature.counterparty.dto.CounterpartySummaryResponse;
import cz.artcollectionmanager.feature.counterparty.model.Counterparty;
import org.springframework.stereotype.Component;

@Component
public class CounterpartyMapper {

    public CounterpartyResponse toResponse(Counterparty counterparty) {
        return new CounterpartyResponse(
                counterparty.getId(),
                counterparty.getName(),
                counterparty.getType(),
                counterparty.getEmail(),
                counterparty.getPhone(),
                counterparty.getNote(),
                counterparty.getCreatedAt(),
                counterparty.getUpdatedAt()
        );
    }

    public CounterpartySummaryResponse toSummaryResponse(Counterparty counterparty) {
        return new CounterpartySummaryResponse(
                counterparty.getId(),
                counterparty.getName(),
                counterparty.getType()
        );
    }
}
