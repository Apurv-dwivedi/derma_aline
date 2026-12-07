package com.dermaaline.backend.dto;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Shared Spring Data pagination helper enforcing bounded page sizes (max 100)
 * and clean metadata headers without breaking array-based portal responses.
 */
public final class PaginationUtils {

    public static final int DEFAULT_PAGE_SIZE = 50;
    public static final int MAX_PAGE_SIZE = 100;

    private PaginationUtils() {}

    public static Pageable createPageable(int page, int size, Sort sort) {
        int safePage = Math.max(0, page);
        int safeSize = Math.max(1, Math.min(size <= 0 ? DEFAULT_PAGE_SIZE : size, MAX_PAGE_SIZE));
        return sort != null ? PageRequest.of(safePage, safeSize, sort) : PageRequest.of(safePage, safeSize);
    }

    public static <T> ResponseEntity<?> toResponse(Page<?> pageMeta, List<T> content, boolean pagedEnvelope) {
        List<T> safeContent = content != null ? content : Collections.emptyList();
        long totalElements = pageMeta != null ? pageMeta.getTotalElements() : safeContent.size();
        int totalPages = pageMeta != null ? pageMeta.getTotalPages() : 1;
        int pageNumber = pageMeta != null ? pageMeta.getNumber() : 0;
        int pageSize = pageMeta != null ? pageMeta.getSize() : Math.max(safeContent.size(), DEFAULT_PAGE_SIZE);

        ResponseEntity.BodyBuilder builder = ResponseEntity.ok()
                .header("X-Total-Count", String.valueOf(totalElements))
                .header("X-Total-Pages", String.valueOf(totalPages))
                .header("X-Page-Number", String.valueOf(pageNumber))
                .header("X-Page-Size", String.valueOf(pageSize));

        if (!pagedEnvelope) {
            return builder.body(safeContent);
        }

        Map<String, Object> envelope = new LinkedHashMap<>();
        envelope.put("content", safeContent);
        envelope.put("page", pageNumber);
        envelope.put("size", pageSize);
        envelope.put("totalElements", totalElements);
        envelope.put("totalPages", totalPages);
        return builder.body(envelope);
    }
}
