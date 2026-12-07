package io.mcpgateway.adapter.out.persistence;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.mcpgateway.adapter.out.persistence.mapper.AgentEntityMapper;
import io.mcpgateway.adapter.out.persistence.mapper.OperationEntityMapper;
import io.mcpgateway.adapter.out.persistence.mapper.OperationJsonCodec;
import io.mcpgateway.adapter.out.persistence.mapper.SchemaJsonCodec;
import io.mcpgateway.adapter.out.persistence.repository.AgentJpaRepository;
import io.mcpgateway.adapter.out.persistence.repository.AuditJpaRepository;
import io.mcpgateway.adapter.out.persistence.repository.GatewayJpaRepository;
import io.mcpgateway.adapter.out.persistence.repository.OperationJpaRepository;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Bean;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/** A minimal JPA context for the adapter contract tests. */
@SpringBootConfiguration
@EnableAutoConfiguration
@EntityScan(basePackages = "io.mcpgateway.adapter.out.persistence.entity")
@EnableJpaRepositories(basePackages = "io.mcpgateway.adapter.out.persistence.repository")
class PersistenceTestApplication {

  @Bean
  ObjectMapper objectMapper() {
    return new ObjectMapper().findAndRegisterModules();
  }

  @Bean
  SchemaJsonCodec schemaJsonCodec(ObjectMapper objectMapper) {
    return new SchemaJsonCodec(objectMapper);
  }

  @Bean
  OperationJsonCodec operationJsonCodec(
      ObjectMapper objectMapper, SchemaJsonCodec schemaJsonCodec) {
    return new OperationJsonCodec(objectMapper, schemaJsonCodec);
  }

  @Bean
  OperationEntityMapper operationEntityMapper(OperationJsonCodec codec) {
    return new OperationEntityMapper(codec);
  }

  @Bean
  AgentEntityMapper agentEntityMapper(ObjectMapper objectMapper) {
    return new AgentEntityMapper(objectMapper);
  }

  @Bean
  GatewayRepositoryAdapter gatewayRepositoryAdapter(GatewayJpaRepository repository) {
    return new GatewayRepositoryAdapter(repository);
  }

  @Bean
  OperationRepositoryAdapter operationRepositoryAdapter(
      OperationJpaRepository repository, OperationEntityMapper mapper) {
    return new OperationRepositoryAdapter(repository, mapper);
  }

  @Bean
  AgentRepositoryAdapter agentRepositoryAdapter(
      AgentJpaRepository repository, AgentEntityMapper mapper) {
    return new AgentRepositoryAdapter(repository, mapper);
  }

  @Bean
  AuditRepositoryAdapter auditRepositoryAdapter(AuditJpaRepository repository) {
    return new AuditRepositoryAdapter(repository);
  }
}
