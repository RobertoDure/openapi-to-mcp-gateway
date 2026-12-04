package io.mcpgateway.domain.schema;

import java.util.List;
import java.util.Objects;

/** Annotations carried through normalisation: the hints a model uses to fill arguments. */
public record SchemaMeta(
    String title,
    String description,
    String format,
    Object defaultValue,
    Object example,
    List<String> enumValues,
    boolean nullable,
    boolean deprecated) {

  public SchemaMeta {
    enumValues = enumValues == null ? List.of() : List.copyOf(enumValues);
  }

  public static SchemaMeta empty() {
    return new SchemaMeta(null, null, null, null, null, List.of(), false, false);
  }

  public static SchemaMeta description(String description) {
    return new SchemaMeta(null, description, null, null, null, List.of(), false, false);
  }

  public boolean isEmpty() {
    return title == null
        && description == null
        && format == null
        && defaultValue == null
        && example == null
        && enumValues.isEmpty()
        && !nullable
        && !deprecated;
  }

  public SchemaMeta withDescription(String newDescription) {
    return new SchemaMeta(
        title, newDescription, format, defaultValue, example, enumValues, nullable, deprecated);
  }

  public SchemaMeta asNullable() {
    return new SchemaMeta(
        title, description, format, defaultValue, example, enumValues, true, deprecated);
  }

  @Override
  public boolean equals(Object other) {
    if (this == other) {
      return true;
    }
    if (!(other instanceof SchemaMeta meta)) {
      return false;
    }
    return Objects.equals(title, meta.title)
        && Objects.equals(description, meta.description)
        && Objects.equals(format, meta.format)
        && Objects.equals(defaultValue, meta.defaultValue)
        && Objects.equals(example, meta.example)
        && Objects.equals(enumValues, meta.enumValues)
        && nullable == meta.nullable
        && deprecated == meta.deprecated;
  }

  @Override
  public int hashCode() {
    return Objects.hash(
        title, description, format, defaultValue, example, enumValues, nullable, deprecated);
  }
}
