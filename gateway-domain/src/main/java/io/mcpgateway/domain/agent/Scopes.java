package io.mcpgateway.domain.agent;

import io.mcpgateway.domain.exception.DomainValidationException;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

/** An immutable, case-sensitive set of OAuth scopes. */
public final class Scopes {

  private final Set<String> values;

  private Scopes(Set<String> values) {
    this.values = Set.copyOf(new LinkedHashSet<>(values));
  }

  public static Scopes of(Collection<String> values) {
    if (values == null) {
      throw new DomainValidationException("Scopes collection must not be null");
    }
    Set<String> cleaned = new LinkedHashSet<>();
    for (String value : values) {
      if (value == null || value.isBlank()) {
        throw new DomainValidationException("Scope must not be blank");
      }
      cleaned.add(value);
    }
    return new Scopes(cleaned);
  }

  public static Scopes of(String... values) {
    return of(java.util.Arrays.asList(values));
  }

  public static Scopes empty() {
    return new Scopes(Set.of());
  }

  public boolean contains(String scope) {
    return values.contains(scope);
  }

  public boolean containsAll(Collection<String> required) {
    return values.containsAll(required);
  }

  public boolean intersects(Collection<String> other) {
    return other.stream().anyMatch(values::contains);
  }

  public boolean isEmpty() {
    return values.isEmpty();
  }

  public Set<String> asSet() {
    return values;
  }

  public Scopes plus(Collection<String> extra) {
    Set<String> merged = new LinkedHashSet<>(values);
    merged.addAll(extra);
    return new Scopes(merged);
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof Scopes scopes && values.equals(scopes.values);
  }

  @Override
  public int hashCode() {
    return Objects.hash(values);
  }

  @Override
  public String toString() {
    return new TreeSet<>(values).toString();
  }
}
