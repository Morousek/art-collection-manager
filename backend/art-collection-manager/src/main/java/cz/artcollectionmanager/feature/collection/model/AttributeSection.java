package cz.artcollectionmanager.feature.collection.model;

/**
 * Logical grouping for collection attributes.
 * Displayed in fixed order: GENERAL → PARAMETERS → CONDITION → OTHER.
 */
public enum AttributeSection {
    /** General descriptive information (e.g. description). */
    GENERAL,
    /** Technical and physical parameters (e.g. year, technique, dimensions). */
    PARAMETERS,
    /** Condition and storage location. */
    CONDITION,
    /** Default section for custom attributes without a specific grouping. */
    OTHER
}
