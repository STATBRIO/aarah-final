package com.aarah.backend.common.api;

import org.springframework.data.domain.Page;

import java.util.List;

/**
 * Standard pagination envelope for API responses.
 *
 * @param <T> payload row type
 */
public class PageResponse<T> {

    private List<T> items;
    private long totalElements;
    private int totalPages;
    private int page;
    private int pageSize;

    /**
     * Constructs a page response.
     *
     * @param items         page items
     * @param totalElements total row count
     * @param totalPages    total page count
     * @param page          current zero-based page
     * @param pageSize      current page size
     */
    public PageResponse(List<T> items, long totalElements, int totalPages, int page, int pageSize) {
        this.items = items;
        this.totalElements = totalElements;
        this.totalPages = totalPages;
        this.page = page;
        this.pageSize = pageSize;
    }

    /**
     * Creates a response from a Spring {@link Page}.
     *
     * @param p source page
     * @param <T> payload type
     * @return page response
     */
    public static <T> PageResponse<T> from(Page<T> p) {
        return new PageResponse<>(
                p.getContent(),
                p.getTotalElements(),
                p.getTotalPages(),
                p.getNumber(),
                p.getSize()
        );
    }

    public List<T> getItems() {
        return items;
    }

    public long getTotalElements() {
        return totalElements;
    }

    public int getTotalPages() {
        return totalPages;
    }

    public int getPage() {
        return page;
    }

    public int getPageSize() {
        return pageSize;
    }
}
