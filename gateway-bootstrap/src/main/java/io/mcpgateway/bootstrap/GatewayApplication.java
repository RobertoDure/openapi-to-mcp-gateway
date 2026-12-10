package io.mcpgateway.bootstrap;

import io.mcpgateway.bootstrap.config.GatewayProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.ComponentScan;

/** The composition root. Nothing else constructs adapters. */
@SpringBootApplication
@ComponentScan(basePackages = {"io.mcpgateway.bootstrap", "io.mcpgateway.adapter.in.rest"})
@EnableConfigurationProperties(GatewayProperties.class)
public class GatewayApplication {

  public static void main(String[] args) {
    SpringApplication.run(GatewayApplication.class, args);
  }
}
