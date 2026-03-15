package cz.artcollectionmanager.feature.collection.model;

import java.util.List;

import static cz.artcollectionmanager.feature.collection.model.AttributeDataType.*;

public enum CollectionType {

    ARTWORK(List.of(
            new AttributeTemplate("Description",      "description",      TEXT,   List.of()),
            new AttributeTemplate("Year of creation", "year_of_creation", NUMBER, List.of()),
            new AttributeTemplate("Technique",        "technique",        SELECT,
                    List.of("Oil on canvas", "Acrylic", "Watercolor", "Drawing", "Print", "Sculpture", "Photography", "Other")),
            new AttributeTemplate("Width (mm)",       "width_mm",         NUMBER, List.of()),
            new AttributeTemplate("Height (mm)",      "height_mm",        NUMBER, List.of()),
            new AttributeTemplate("Depth (mm)",       "depth_mm",         NUMBER, List.of()),
            new AttributeTemplate("Storage location", "storage_location", TEXT,   List.of())
    )),

    NUMISMATICS(List.of(
            new AttributeTemplate("Description",   "description",   TEXT,   List.of()),
            new AttributeTemplate("Year of issue", "year_of_issue", NUMBER, List.of()),
            new AttributeTemplate("Mint",          "mint",          TEXT,   List.of()),
            new AttributeTemplate("Material",      "material",      SELECT,
                    List.of("Gold", "Silver", "Bronze", "Copper", "Nickel", "Other"))
    )),

    PHILATELY(List.of(
            new AttributeTemplate("Description",   "description",   TEXT,   List.of()),
            new AttributeTemplate("Year of issue", "year_of_issue", NUMBER, List.of()),
            new AttributeTemplate("Country",       "country",       TEXT,   List.of()),
            new AttributeTemplate("Nominal value", "nominal_value", TEXT,   List.of()),
            new AttributeTemplate("Width (mm)",    "width_mm",      NUMBER, List.of()),
            new AttributeTemplate("Height (mm)",   "height_mm",     NUMBER, List.of())
    )),

    MINERALS(List.of(
            new AttributeTemplate("Description",  "description",  TEXT,   List.of()),
            new AttributeTemplate("Mineral type", "mineral_type", TEXT,   List.of()),
            new AttributeTemplate("Locality",     "locality",     TEXT,   List.of()),
            new AttributeTemplate("Weight (g)",   "weight_g",     NUMBER, List.of()),
            new AttributeTemplate("Width (mm)",   "width_mm",     NUMBER, List.of()),
            new AttributeTemplate("Height (mm)",  "height_mm",    NUMBER, List.of()),
            new AttributeTemplate("Depth (mm)",   "depth_mm",     NUMBER, List.of())
    )),

    OTHER(List.of(
            new AttributeTemplate("Description", "description", TEXT, List.of())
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
            List<String> options
    ) {}
}
