package com.homesbuilding.customersupport.dto;

import java.util.List;

import org.springframework.data.domain.Page;

/**
 * Stable pagination envelope. {@code page} is zero-based. Clients can keep requesting
 * {@code page + 1} while {@code hasNext} is true.
 */
public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages,
		boolean first, boolean last, boolean hasNext) {

	public static <T> PageResponse<T> from(Page<T> page) {
		return new PageResponse<>(page.getContent(), page.getNumber(), page.getSize(), page.getTotalElements(),
				page.getTotalPages(), page.isFirst(), page.isLast(), page.hasNext());
	}
}
