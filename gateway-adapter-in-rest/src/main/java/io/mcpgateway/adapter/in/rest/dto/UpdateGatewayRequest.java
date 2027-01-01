package io.mcpgateway.adapter.in.rest.dto;

/** Editable gateway details. */
public record UpdateGatewayRequest(String name, String baseUrl, String specUrl) {}
