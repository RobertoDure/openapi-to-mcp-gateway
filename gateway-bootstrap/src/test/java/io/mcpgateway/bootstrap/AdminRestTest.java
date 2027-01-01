package io.mcpgateway.bootstrap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import io.mcpgateway.application.command.CallerIdentity;
import io.mcpgateway.application.command.InvokeToolCommand;
import io.mcpgateway.application.fakes.TestFixtures;
import io.mcpgateway.application.port.in.InvokeTool;
import io.mcpgateway.domain.agent.Scopes;
import io.mcpgateway.domain.gateway.GatewayId;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/** Every admin endpoint over HTTP, with DTOs and RFC 7807 errors. */
@SpringBootTest(
    classes = TestMcpApplication.class,
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AdminRestTest {

  private String tenant;

  @Autowired WebApplicationContext context;
  @Autowired InvokeTool invokeTool;

  MockMvc mvc;

  @BeforeEach
  void setUp() {
    tenant = java.util.UUID.randomUUID().toString();
    mvc = MockMvcBuilders.webAppContextSetup(context).build();
  }

  @Test
  void fullGatewayLifecycle() throws Exception {
    MvcResult created =
        mvc.perform(
                post("/api/v1/gateways")
                    .header("X-Tenant-Id", tenant)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"name\":\"pets\",\"specUrl\":\"https://spec.test/pets\"}"))
            .andExpect(status().isCreated())
            .andExpect(header().exists("Location"))
            .andExpect(jsonPath("$.status").value("READY"))
            .andExpect(jsonPath("$.toolCount").value(3))
            .andReturn();
    String gatewayId = JsonPath.read(created.getResponse().getContentAsString(), "$.gatewayId");

    mvc.perform(get("/api/v1/gateways").header("X-Tenant-Id", tenant))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.total").value(1))
        .andExpect(jsonPath("$.items[0].gatewayId").value(gatewayId));

    mvc.perform(get("/api/v1/gateways/" + gatewayId).header("X-Tenant-Id", tenant))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value("pets"));

    mvc.perform(get("/api/v1/gateways/" + gatewayId + "/tools").header("X-Tenant-Id", tenant))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.mode").value("FLAT"))
        .andExpect(jsonPath("$.tools.length()").value(3));

    mvc.perform(post("/api/v1/gateways/" + gatewayId + "/refresh").header("X-Tenant-Id", tenant))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.unchanged").value(3))
        .andExpect(jsonPath("$.added.length()").value(0));

    invokeTool.handle(
        new InvokeToolCommand(
            GatewayId.of(gatewayId),
            "getPet",
            Map.of("petId", "9"),
            new CallerIdentity(TestFixtures.AGENT, TestFixtures.TENANT, Scopes.of("pets:read"))));

    mvc.perform(get("/api/v1/audit").header("X-Tenant-Id", tenant).param("gatewayId", gatewayId))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.total").value(1))
        .andExpect(jsonPath("$.items[0].outcome").value("SUCCESS"))
        .andExpect(
            jsonPath("$.items[0].requestFingerprint")
                .value(org.hamcrest.Matchers.matchesPattern("[0-9a-f]{64}")));

    mvc.perform(delete("/api/v1/gateways/" + gatewayId).header("X-Tenant-Id", tenant))
        .andExpect(status().isNoContent());

    mvc.perform(get("/api/v1/gateways/" + gatewayId).header("X-Tenant-Id", tenant))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("not_found"));
  }

  @Test
  void editsGatewayDetailsAndStoresCredential() throws Exception {
    MvcResult created =
        mvc.perform(
                post("/api/v1/gateways")
                    .header("X-Tenant-Id", tenant)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"name\":\"editable\",\"specUrl\":\"https://spec.test/pets\"}"))
            .andExpect(status().isCreated())
            .andReturn();
    String gatewayId = JsonPath.read(created.getResponse().getContentAsString(), "$.gatewayId");

    mvc.perform(
            put("/api/v1/gateways/" + gatewayId)
                .header("X-Tenant-Id", tenant)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"name\":\"edited\",\"baseUrl\":\"https://api-v2.test\",\"specUrl\":\"https://spec.test/v2\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value("edited"))
        .andExpect(jsonPath("$.baseUrl").value("https://api-v2.test"))
        .andExpect(jsonPath("$.specUrl").value("https://spec.test/v2"))
        .andExpect(jsonPath("$.toolCount").value(3));

    mvc.perform(get("/api/v1/gateways/" + gatewayId + "/credential").header("X-Tenant-Id", tenant))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.configured").value(false));

    mvc.perform(
            put("/api/v1/gateways/" + gatewayId + "/credential")
                .header("X-Tenant-Id", tenant)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"kind\":\"API_KEY_HEADER\",\"parameterName\":\"X-API-KEY\",\"secret\":\"top-secret\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.configured").value(true))
        .andExpect(jsonPath("$.kind").value("API_KEY_HEADER"))
        .andExpect(jsonPath("$.parameterName").value("X-API-KEY"))
        .andExpect(jsonPath("$.source").value("database"))
        .andExpect(jsonPath("$.secret").doesNotExist());

    mvc.perform(
            put("/api/v1/gateways/" + gatewayId + "/credential")
                .header("X-Tenant-Id", tenant)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"kind\":\"API_KEY_HEADER\",\"parameterName\":\"X-API-KEY\",\"secret\":\"\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.configured").value(true));

    mvc.perform(
            delete("/api/v1/gateways/" + gatewayId + "/credential").header("X-Tenant-Id", tenant))
        .andExpect(status().isNoContent());

    mvc.perform(get("/api/v1/gateways/" + gatewayId + "/credential").header("X-Tenant-Id", tenant))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.configured").value(false));
  }

  @Test
  void provisionsAnAgentAndShowsTheKeyOnce() throws Exception {
    MvcResult result =
        mvc.perform(
                post("/api/v1/agents")
                    .header("X-Tenant-Id", tenant)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"name\":\"assistant\",\"scopes\":[\"pets:read\"]}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.scopes[0]").value("pets:read"))
            .andReturn();
    String apiKey = JsonPath.read(result.getResponse().getContentAsString(), "$.apiKey");
    String agentId = JsonPath.read(result.getResponse().getContentAsString(), "$.agentId");
    assertThat(apiKey).startsWith(agentId + ".");
  }

  @Test
  void rejectsAnotherTenantsGateway() throws Exception {
    MvcResult created =
        mvc.perform(
                post("/api/v1/gateways")
                    .header("X-Tenant-Id", tenant)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"name\":\"private\",\"specDocument\":\"{}\"}"))
            .andExpect(status().isCreated())
            .andReturn();
    String gatewayId = JsonPath.read(created.getResponse().getContentAsString(), "$.gatewayId");

    mvc.perform(
            get("/api/v1/gateways/" + gatewayId)
                .header("X-Tenant-Id", "00000000-0000-0000-0000-000000000099"))
        .andExpect(status().isNotFound());
  }
}
