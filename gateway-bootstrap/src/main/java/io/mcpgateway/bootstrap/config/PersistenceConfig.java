package io.mcpgateway.bootstrap.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.mcpgateway.adapter.out.persistence.AgentRepositoryAdapter;
import io.mcpgateway.adapter.out.persistence.AuditRepositoryAdapter;
import io.mcpgateway.adapter.out.persistence.GatewayCredentialRepositoryAdapter;
import io.mcpgateway.adapter.out.persistence.GatewayRepositoryAdapter;
import io.mcpgateway.adapter.out.persistence.OperationRepositoryAdapter;
import io.mcpgateway.adapter.out.persistence.mapper.AgentEntityMapper;
import io.mcpgateway.adapter.out.persistence.mapper.OperationEntityMapper;
import io.mcpgateway.adapter.out.persistence.mapper.OperationJsonCodec;
import io.mcpgateway.adapter.out.persistence.mapper.SchemaJsonCodec;
import io.mcpgateway.adapter.out.persistence.repository.AgentJpaRepository;
import io.mcpgateway.adapter.out.persistence.repository.AuditJpaRepository;
import io.mcpgateway.adapter.out.persistence.repository.GatewayJpaRepository;
import io.mcpgateway.adapter.out.persistence.repository.OperationJpaRepository;
import io.mcpgateway.adapter.out.persistence.repository.UpstreamCredentialJpaRepository;
import io.mcpgateway.application.port.out.AgentRepository;
import io.mcpgateway.application.port.out.CredentialCipher;
import io.mcpgateway.application.port.out.GatewayCredentialRepository;
import io.mcpgateway.application.port.out.GatewayRepository;
import io.mcpgateway.application.port.out.OperationRepository;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/** Wires the persistence adapters. Only this package knows they are JPA. */
@Configuration
@Profile("!test")
@EntityScan(basePackages = "io.mcpgateway.adapter.out.persistence.entity")
@EnableJpaRepositories(basePackages = "io.mcpgateway.adapter.out.persistence.repository")
public class PersistenceConfig {

  @Bean
  ObjectMapper persistenceObjectMapper() {
    return new ObjectMapper().findAndRegisterModules();
  }

  @Bean
  SchemaJsonCodec schemaJsonCodec(ObjectMapper persistenceObjectMapper) {
    return new SchemaJsonCodec(persistenceObjectMapper);
  }

  @Bean
  OperationJsonCodec operationJsonCodec(
      ObjectMapper persistenceObjectMapper, SchemaJsonCodec schemaJsonCodec) {
    return new OperationJsonCodec(persistenceObjectMapper, schemaJsonCodec);
  }

  @Bean
  OperationEntityMapper operationEntityMapper(OperationJsonCodec codec) {
    return new OperationEntityMapper(codec);
  }

  @Bean
  AgentEntityMapper agentEntityMapper(ObjectMapper persistenceObjectMapper) {
    return new AgentEntityMapper(persistenceObjectMapper);
  }

  @Bean
  GatewayRepository gatewayRepository(GatewayJpaRepository repository) {
    return new GatewayRepositoryAdapter(repository);
  }

  @Bean
  OperationRepository operationRepository(
      OperationJpaRepository repository, OperationEntityMapper mapper) {
    return new OperationRepositoryAdapter(repository, mapper);
  }

  @Bean
  AgentRepository agentRepository(AgentJpaRepository repository, AgentEntityMapper mapper) {
    return new AgentRepositoryAdapter(repository, mapper);
  }

  @Bean
  AuditRepositoryAdapter auditRepositoryAdapter(AuditJpaRepository repository) {
    return new AuditRepositoryAdapter(repository);
  }

  @Bean
  GatewayCredentialRepository gatewayCredentialRepository(
      UpstreamCredentialJpaRepository repository, CredentialCipher cipher) {
    return new GatewayCredentialRepositoryAdapter(repository, cipher);
  }
}
