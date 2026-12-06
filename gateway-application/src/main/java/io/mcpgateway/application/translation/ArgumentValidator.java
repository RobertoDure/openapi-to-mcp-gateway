package io.mcpgateway.application.translation;

import io.mcpgateway.application.exception.InvalidArguments;
import io.mcpgateway.domain.schema.ArraySchema;
import io.mcpgateway.domain.schema.ObjectSchema;
import io.mcpgateway.domain.schema.ScalarSchema;
import io.mcpgateway.domain.schema.ScalarType;
import io.mcpgateway.domain.schema.SchemaNode;
import io.mcpgateway.domain.schema.SchemaRef;
import io.mcpgateway.domain.schema.UnionSchema;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.Map;

/** Validates tool arguments against the normalised input schema. */
public final class ArgumentValidator {

  public void validate(SchemaNode schema, Map<String, Object> arguments) {
    validate(schema, (Object) arguments, "$");
  }

  /** Validates a single value, for arrays and union variants. */
  public void validate(SchemaNode schema, Object value) {
    validate(schema, value, "$");
  }

  private void validate(SchemaNode schema, Object value, String path) {
    if (schema instanceof ObjectSchema object) {
      validateObject(object, value, path);
    } else if (schema instanceof ArraySchema array) {
      validateArray(array, value, path);
    } else if (schema instanceof ScalarSchema scalar) {
      validateScalar(scalar, value, path);
    } else if (schema instanceof UnionSchema union) {
      validateUnion(union, value, path);
    } else if (schema instanceof SchemaRef) {
      throw new InvalidArguments("Unresolved schema reference at " + path);
    } else {
      throw new InvalidArguments("Unknown schema at " + path);
    }
  }

  private void validateObject(ObjectSchema schema, Object value, String path) {
    if (!(value instanceof Map<?, ?> map)) {
      throw new InvalidArguments(path + " must be an object");
    }
    for (String required : schema.required()) {
      if (!map.containsKey(required) || map.get(required) == null) {
        throw new InvalidArguments(path + "." + required + " is required");
      }
    }
    for (Map.Entry<?, ?> entry : map.entrySet()) {
      String name = String.valueOf(entry.getKey());
      SchemaNode property = schema.properties().get(name);
      if (property == null) {
        if (!schema.additionalProperties()) {
          throw new InvalidArguments(path + "." + name + " is not allowed");
        }
        continue;
      }
      validate(property, entry.getValue(), path + "." + name);
    }
  }

  private void validateArray(ArraySchema schema, Object value, String path) {
    Collection<?> items;
    if (value instanceof Collection<?> collection) {
      items = collection;
    } else if (value instanceof Object[] array) {
      items = java.util.Arrays.asList(array);
    } else {
      throw new InvalidArguments(path + " must be an array");
    }
    int index = 0;
    for (Object item : items) {
      validate(schema.items(), item, path + "[" + index + "]");
      index++;
    }
  }

  private void validateScalar(ScalarSchema schema, Object value, String path) {
    if (value == null) {
      throw new InvalidArguments(path + " must not be null");
    }
    boolean matches =
        switch (schema.type()) {
          case STRING -> value instanceof CharSequence;
          case INTEGER ->
              value instanceof Integer
                  || value instanceof Long
                  || value instanceof Short
                  || value instanceof Byte
                  || (value instanceof Number number
                      && number.doubleValue() == Math.rint(number.doubleValue()));
          case NUMBER -> value instanceof Number;
          case BOOLEAN -> value instanceof Boolean;
          case NULL -> false;
          case ANY -> true;
        };
    if (!matches) {
      throw new InvalidArguments(path + " must be of type " + schema.type().name().toLowerCase());
    }
    if (!schema.meta().enumValues().isEmpty()) {
      String actual = String.valueOf(value);
      if (!schema.meta().enumValues().contains(actual)) {
        throw new InvalidArguments(path + " must be one of " + schema.meta().enumValues());
      }
    }
    if (schema.type() == ScalarType.NUMBER && value instanceof String) {
      try {
        new BigDecimal((String) value);
      } catch (NumberFormatException e) {
        throw new InvalidArguments(path + " must be a number");
      }
    }
  }

  private void validateUnion(UnionSchema schema, Object value, String path) {
    InvalidArguments last = null;
    for (SchemaNode variant : schema.variants()) {
      if (value == null
          && variant instanceof ScalarSchema scalar
          && scalar.type() == ScalarType.NULL) {
        return;
      }
      try {
        validate(variant, value, path);
        return;
      } catch (InvalidArguments e) {
        last = e;
      }
    }
    if (value == null) {
      return;
    }
    throw last == null ? new InvalidArguments(path + " does not match any variant") : last;
  }
}
