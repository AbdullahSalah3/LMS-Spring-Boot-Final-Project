package org.example.lmsservice.catalog.dto;

import java.util.List;

public record CoursePageResponse(List<CourseListItem> items, int page, int size, long totalItems, int totalPages) {
}