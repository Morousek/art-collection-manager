package cz.artcollectionmanager.feature.collection.model;

import java.util.ArrayList;
import java.util.List;

public class SystemAttributeTemplates {

    private SystemAttributeTemplates() {}

    /**
     * Builds system {@link CollectionAttribute} entities for the given collection type.
     * Options are attached via the bidirectional {@code CollectionAttribute.options} list
     * and will be persisted by cascade when the attribute is saved.
     */
    public static List<CollectionAttribute> forType(CollectionType type, Collection collection) {
        List<CollectionAttribute> result = new ArrayList<>();
        List<CollectionType.AttributeTemplate> templates = type.getSystemAttributes();

        for (int i = 0; i < templates.size(); i++) {
            CollectionType.AttributeTemplate t = templates.get(i);

            CollectionAttribute attr = CollectionAttribute.builder()
                    .collection(collection)
                    .name(t.name())
                    .key(t.key())
                    .dataType(t.dataType())
                    .position(i)
                    .system(true)
                    .required(false)
                    .section(t.section())
                    .build();

            if (!t.options().isEmpty()) {
                List<CollectionAttributeOption> options = new ArrayList<>();
                for (int j = 0; j < t.options().size(); j++) {
                    options.add(CollectionAttributeOption.builder()
                            .attribute(attr)
                            .label(t.options().get(j))
                            .value(toSlug(t.options().get(j)))
                            .position(j)
                            .build());
                }
                attr.setOptions(options);
            }

            result.add(attr);
        }
        return result;
    }

    private static String toSlug(String label) {
        return label.toLowerCase()
                .replaceAll("[^a-z0-9]", "_")
                .replaceAll("_+", "_")
                .replaceAll("^_|_$", "");
    }
}
