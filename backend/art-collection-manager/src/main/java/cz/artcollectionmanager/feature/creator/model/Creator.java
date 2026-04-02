package cz.artcollectionmanager.feature.creator.model;

import cz.artcollectionmanager.common.audit.AuditableEntity;
import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table(name = "creator")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Creator extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID organizationId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CreatorType type;

    private String firstName;
    private String lastName;

    @Column(nullable = false)
    private String name;

    private Integer yearFrom;
    private Integer yearTo;

    private String country;
    private String biography;
}
