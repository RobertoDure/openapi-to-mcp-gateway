package io.mcpgateway.bootstrap.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class OriginValidationFilterTest {

  @Test
  void rejectsAnOriginThatIsNotAllowed() throws Exception {
    OriginValidationFilter filter = new OriginValidationFilter(List.of("https://app.example.test"));
    MockHttpServletRequest request =
        new MockHttpServletRequest("POST", "/mcp/00000000-0000-0000-0000-000000000001");
    request.setServerName("gateway.example.test");
    request.addHeader("Origin", "https://evil.example.test");
    MockHttpServletResponse response = new MockHttpServletResponse();

    filter.doFilter(request, response, new MockFilterChain());

    assertThat(response.getStatus()).isEqualTo(403);
  }

  @Test
  void allowsAnAllowedOriginAndTheSameOrigin() throws Exception {
    OriginValidationFilter filter = new OriginValidationFilter(List.of("https://app.example.test"));
    MockHttpServletRequest allowed = new MockHttpServletRequest("POST", "/mcp/x");
    allowed.addHeader("Origin", "https://app.example.test");
    MockHttpServletResponse allowedResponse = new MockHttpServletResponse();
    filter.doFilter(allowed, allowedResponse, new MockFilterChain());
    assertThat(allowedResponse.getStatus()).isEqualTo(200);

    MockHttpServletRequest same = new MockHttpServletRequest("POST", "/mcp/x");
    same.setScheme("http");
    same.setServerName("localhost");
    same.setServerPort(8080);
    same.addHeader("Origin", "http://localhost:8080");
    MockHttpServletResponse sameResponse = new MockHttpServletResponse();
    filter.doFilter(same, sameResponse, new MockFilterChain());
    assertThat(sameResponse.getStatus()).isEqualTo(200);
  }
}
