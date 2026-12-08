package io.mcpgateway.bootstrap;

import io.mcpgateway.domain.operation.HttpMethod;
import io.mcpgateway.domain.operation.Operation;
import io.mcpgateway.domain.operation.Parameter;
import io.mcpgateway.domain.operation.ParameterLocation;
import io.mcpgateway.domain.operation.ParsedApi;
import io.mcpgateway.domain.operation.PathTemplate;
import io.mcpgateway.domain.schema.ObjectSchema;
import io.mcpgateway.domain.schema.ScalarSchema;
import io.mcpgateway.domain.schema.ScalarType;
import io.mcpgateway.domain.schema.SchemaMeta;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** A second, deliberately different API, to prove per-gateway isolation. */
final class WeatherFixtures {

  private WeatherFixtures() {}

  static ParsedApi weatherApi() {
    Operation getWeather =
        new Operation(
            "getWeather",
            HttpMethod.GET,
            new PathTemplate("/weather/{city}"),
            "Get weather",
            "Returns the forecast for a city",
            List.of("weather"),
            List.of(
                new Parameter(
                    "city",
                    ParameterLocation.PATH,
                    true,
                    new ScalarSchema(ScalarType.STRING, SchemaMeta.description("City name")))),
            null,
            Map.of(
                "200",
                new ObjectSchema(
                    Map.of(
                        "city", new ScalarSchema(ScalarType.STRING, SchemaMeta.empty()),
                        "celsius", new ScalarSchema(ScalarType.NUMBER, SchemaMeta.empty())),
                    Set.of("city"),
                    true,
                    SchemaMeta.empty())),
            Set.of("weather:read"),
            false);
    return new ParsedApi(
        "Weather", "1.0.0", "https://weather.example.test", List.of(getWeather), Map.of());
  }
}
