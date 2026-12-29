package com.esprit.awd.marketing.controller;

import com.esprit.awd.marketing.exception.BadRequestException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.Set;

final class PaginationUtils {

    private PaginationUtils() {}

    static Pageable buildPageable(int page,
                                  int size,
                                  String sortBy,
                                  String direction,
                                  Set<String> allowedSortFields,
                                  String defaultSortField) {
        String resolvedSort = (sortBy == null || sortBy.isBlank()) ? defaultSortField : sortBy.trim();
        if (!allowedSortFields.contains(resolvedSort)) {
            throw new BadRequestException(
                    "Champ de tri invalide : '" + resolvedSort + "'. Valeurs autorisees : " + allowedSortFields);
        }
        Sort sort = "asc".equalsIgnoreCase(direction)
                ? Sort.by(resolvedSort).ascending()
                : Sort.by(resolvedSort).descending();
        return PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 100), sort);
    }
}
