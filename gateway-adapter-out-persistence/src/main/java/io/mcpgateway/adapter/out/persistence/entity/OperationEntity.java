package io.mcpgateway.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/** Persistence record for one derived operation. Schemas live in jsonb columns. */
@Entity
@Table(name = "operation")
public class OperationEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "gateway_id", nullable = false)
  private UUID gatewayId;

  @Column(name = "operation_key", nullable = false)
  private String operationKey;

  @Column(name = "operation_id")
  private String operationId;

  @Column(nullable = false)
  private String method;

  @Column(nullable = false)
  private String path;

  @Column(columnDefinition = "text")
  private String summary;

  @Column(columnDefinition = "text")
  private String description;

  @Column(name = "tags_json", columnDefinition = "jsonb")
  private String tagsJson;

  @Column(name = "parameters_json", columnDefinition = "jsonb")
  private String parametersJson;

  @Column(name = "request_body_json", columnDefinition = "jsonb")
  private String requestBodyJson;

  @Column(name = "responses_json", columnDefinition = "jsonb")
  private String responsesJson;

  @Column(name = "scopes_json", columnDefinition = "jsonb")
  private String scopesJson;

  @Column(nullable = false)
  private boolean deprecated;

  protected OperationEntity() {}

  public OperationEntity(
      UUID gatewayId,
      String operationKey,
      String operationId,
      String method,
      String path,
      String summary,
      String description,
      String tagsJson,
      String parametersJson,
      String requestBodyJson,
      String responsesJson,
      String scopesJson,
      boolean deprecated) {
    this.gatewayId = gatewayId;
    this.operationKey = operationKey;
    this.operationId = operationId;
    this.method = method;
    this.path = path;
    this.summary = summary;
    this.description = description;
    this.tagsJson = tagsJson;
    this.parametersJson = parametersJson;
    this.requestBodyJson = requestBodyJson;
    this.responsesJson = responsesJson;
    this.scopesJson = scopesJson;
    this.deprecated = deprecated;
  }

  public UUID getGatewayId() {
    return gatewayId;
  }

  public String getOperationKey() {
    return operationKey;
  }

  public String getOperationId() {
    return operationId;
  }

  public String getMethod() {
    return method;
  }

  public String getPath() {
    return path;
  }

  public String getSummary() {
    return summary;
  }

  public String getDescription() {
    return description;
  }

  public String getTagsJson() {
    return tagsJson;
  }

  public String getParametersJson() {
    return parametersJson;
  }

  public String getRequestBodyJson() {
    return requestBodyJson;
  }

  public String getResponsesJson() {
    return responsesJson;
  }

  public String getScopesJson() {
    return scopesJson;
  }

  public boolean isDeprecated() {
    return deprecated;
  }
}
