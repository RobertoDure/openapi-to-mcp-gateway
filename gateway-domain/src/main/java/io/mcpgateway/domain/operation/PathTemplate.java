package io.mcpgateway.domain.operation;

import io.mcpgateway.domain.exception.DomainValidationException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** An OpenAPI path item, such as {@code /pets/{petId}}. */
public record PathTemplate(String value) {

  public PathTemplate {
    if (value == null || !value.startsWith("/")) {
      throw new DomainValidationException("PathTemplate must start with '/': " + value);
    }
    int depth = 0;
    for (int i = 0; i < value.length(); i++) {
      char c = value.charAt(i);
      if (c == '{') {
        depth++;
        if (depth > 1) {
          throw new DomainValidationException("PathTemplate has nested braces: " + value);
        }
      } else if (c == '}') {
        depth--;
        if (depth < 0) {
          throw new DomainValidationException("PathTemplate has unbalanced braces: " + value);
        }
      }
    }
    if (depth != 0) {
      throw new DomainValidationException("PathTemplate has unbalanced braces: " + value);
    }
  }

  public static PathTemplate of(String value) {
    return new PathTemplate(value);
  }

  /** Variable names, in order of appearance. */
  public List<String> variables() {
    List<String> names = new ArrayList<>();
    int start = -1;
    for (int i = 0; i < value.length(); i++) {
      char c = value.charAt(i);
      if (c == '{') {
        start = i + 1;
      } else if (c == '}' && start >= 0) {
        names.add(value.substring(start, i));
        start = -1;
      }
    }
    return List.copyOf(names);
  }

  /** Renders the path, percent-encoding every substituted value. */
  public String render(Map<String, String> values) {
    String rendered = value;
    for (String variable : variables()) {
      String replacement = values.get(variable);
      if (replacement == null) {
        throw new DomainValidationException("No value for path variable " + variable);
      }
      rendered =
          rendered.replace(
              "{" + variable + "}",
              URLEncoder.encode(replacement, StandardCharsets.UTF_8).replace("+", "%20"));
    }
    return rendered;
  }
}
