package cz.artcollectionmanager.feature.collection.model;

import java.util.List;

import static cz.artcollectionmanager.feature.collection.model.AttributeDataType.*;
import static cz.artcollectionmanager.feature.collection.model.AttributeSection.*;

public enum CollectionType {

    ARTWORK(List.of(
            new AttributeTemplate("Description",      "description",      TEXT,   List.of(), GENERAL),
            new AttributeTemplate("Year of creation", "year_of_creation", NUMBER, List.of(), PARAMETERS),
            new AttributeTemplate("Technique",        "technique",        SELECT,
                    List.of("Oil on canvas", "Acrylic", "Watercolor", "Drawing", "Print", "Sculpture", "Photography", "Other"), PARAMETERS),
            new AttributeTemplate("Width (mm)",       "width_mm",         NUMBER, List.of(), PARAMETERS),
            new AttributeTemplate("Height (mm)",      "height_mm",        NUMBER, List.of(), PARAMETERS),
            new AttributeTemplate("Depth (mm)",       "depth_mm",         NUMBER, List.of(), PARAMETERS),
            new AttributeTemplate("Storage location", "storage_location", TEXT,   List.of(), CONDITION)
    )),

    NUMISMATICS(List.of(
            new AttributeTemplate("Description",   "description",   TEXT,   List.of(), GENERAL),
            new AttributeTemplate("Year of issue", "year_of_issue", NUMBER, List.of(), PARAMETERS),
            new AttributeTemplate("Mint",          "mint",          TEXT,   List.of(), PARAMETERS),
            new AttributeTemplate("Material",      "material",      SELECT,
                    List.of("Gold", "Silver", "Bronze", "Copper", "Nickel", "Other"), PARAMETERS)
    )),

    PHILATELY(List.of(
            new AttributeTemplate("Description",   "description",   TEXT,   List.of(), GENERAL),
            new AttributeTemplate("Year of issue", "year_of_issue", NUMBER, List.of(), PARAMETERS),
            new AttributeTemplate("Country",       "country",       TEXT,   List.of(), PARAMETERS),
            new AttributeTemplate("Nominal value", "nominal_value", TEXT,   List.of(), PARAMETERS),
            new AttributeTemplate("Width (mm)",    "width_mm",      NUMBER, List.of(), PARAMETERS),
            new AttributeTemplate("Height (mm)",   "height_mm",     NUMBER, List.of(), PARAMETERS)
    )),

    MINERALS(List.of(
            new AttributeTemplate("Description",  "description",  TEXT,   List.of(), GENERAL),
            new AttributeTemplate("Mineral type", "mineral_type", TEXT,   List.of(), PARAMETERS),
            new AttributeTemplate("Locality",     "locality",     TEXT,   List.of(), PARAMETERS),
            new AttributeTemplate("Weight (g)",   "weight_g",     NUMBER, List.of(), PARAMETERS),
            new AttributeTemplate("Width (mm)",   "width_mm",     NUMBER, List.of(), PARAMETERS),
            new AttributeTemplate("Height (mm)",  "height_mm",    NUMBER, List.of(), PARAMETERS),
            new AttributeTemplate("Depth (mm)",   "depth_mm",     NUMBER, List.of(), PARAMETERS)
    )),

    OTHER(List.of(
            new AttributeTemplate("Description", "description", TEXT, List.of(), GENERAL)
    ));

    // ── System attribute templates ────────────────────────────────────────────

    private final List<AttributeTemplate> systemAttributes;

    CollectionType(List<AttributeTemplate> systemAttributes) {
        this.systemAttributes = systemAttributes;
    }

    public List<AttributeTemplate> getSystemAttributes() {
        return systemAttributes;
    }

    public record AttributeTemplate(
            String name,
            String key,
            AttributeDataType dataType,
            List<String> options,
            AttributeSection section
    ) {}
}
