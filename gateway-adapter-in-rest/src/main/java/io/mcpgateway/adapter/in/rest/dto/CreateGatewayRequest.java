package io.mcpgateway.adapter.in.rest.dto;

/** Request body for POST /api/v1/gateways. Exactly one of specUrl or specDocument. */
public record CreateGatewayRequest(String name, String specUrl, String specDocument) {}
