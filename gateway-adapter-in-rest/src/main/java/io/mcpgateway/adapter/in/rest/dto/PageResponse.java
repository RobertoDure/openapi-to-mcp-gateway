package io.mcpgateway.adapter.in.rest.dto;

import java.util.List;

/** A page of results. */
public record PageResponse<T>(List<T> items, int page, int size, long total) {}
