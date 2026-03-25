package cz.artcollectionmanager.common.dto;

import org.springframework.data.domain.Page;

import java.util.List;

/**
 * Generic pagination wrapper returned by paginated endpoints.
 * Replaces Spring's {@link Page} serialization which includes unnecessary internal fields.
 */
public record PageResponse<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean hasNext
) {
    public static <T> PageResponse<T> of(Page<T> page) {
        return new PageResponse<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.hasNext()
        );
    }
}
