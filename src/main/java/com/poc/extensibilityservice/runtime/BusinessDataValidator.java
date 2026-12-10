package com.poc.extensibilityservice.runtime;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.poc.extensibilityservice.metadata.AttributeDefinition;
import com.poc.extensibilityservice.metadata.ObjectDefinition;

/**
 * Checks a create request against the effective attribute list and converts
 * accepted values to the Java types stored by the runtime.
 */
@Component
public class BusinessDataValidator {

	public Map<String, Object> validateForCreate(ObjectDefinition definition, Map<String, Object> input) {
		if (input == null) {
			throw new InvalidBusinessDataException("Request body is required");
		}
		Map<String, AttributeDefinition> attributes = index(definition);
		for (String name : input.keySet()) {
			if (!attributes.containsKey(name)) {
				throw new InvalidBusinessDataException("Unknown attribute " + name);
			}
		}
		Map<String, Object> normalized = new LinkedHashMap<>();
		for (AttributeDefinition attribute : definition.attributes()) {
			boolean supplied = input.containsKey(attribute.name());
			if (attribute.generated()) {
				if (supplied) {
					throw new InvalidBusinessDataException(
							"Attribute " + attribute.name() + " is generated and cannot be supplied");
				}
				continue;
			}
			Object raw = supplied ? input.get(attribute.name()) : null;
			if (raw == null) {
				if (attribute.mandatory()) {
					throw new InvalidBusinessDataException("Attribute " + attribute.name() + " is mandatory");
				}
				continue;
			}
			normalized.put(attribute.name(), normalize(attribute, raw));
		}
		return normalized;
	}

	public Object normalize(AttributeDefinition attribute, Object raw) {
		if (raw == null) {
			throw invalid(attribute);
		}
		try {
			return switch (attribute.dataType()) {
				case STRING -> asString(raw);
				case LONG -> asLong(raw);
				case DECIMAL -> asDecimal(raw);
				case DATE -> asDate(raw);
			};
		}
		catch (RuntimeException ex) {
			throw invalid(attribute);
		}
	}

	private static Map<String, AttributeDefinition> index(ObjectDefinition definition) {
		Map<String, AttributeDefinition> attributes = new LinkedHashMap<>();
		for (AttributeDefinition attribute : definition.attributes()) {
			attributes.put(attribute.name(), attribute);
		}
		return attributes;
	}

	private static Object asString(Object raw) {
		if (raw instanceof String value) {
			return value;
		}
		throw new IllegalArgumentException("value is not a string");
	}

	private static Long asLong(Object raw) {
		if (raw instanceof Long value) {
			return value;
		}
		if (raw instanceof Integer || raw instanceof Short || raw instanceof Byte) {
			return ((Number) raw).longValue();
		}
		if (raw instanceof BigInteger value) {
			return value.longValueExact();
		}
		if (raw instanceof BigDecimal value) {
			return value.longValueExact();
		}
		if (raw instanceof Double || raw instanceof Float) {
			double value = ((Number) raw).doubleValue();
			if (Double.isNaN(value) || Double.isInfinite(value) || value % 1 != 0) {
				throw new IllegalArgumentException("value is not an integer");
			}
			return ((Number) raw).longValue();
		}
		if (raw instanceof String value) {
			return Long.valueOf(value.trim());
		}
		throw new IllegalArgumentException("value is not an integer");
	}

	private static BigDecimal asDecimal(Object raw) {
		if (raw instanceof BigDecimal value) {
			return value;
		}
		if (raw instanceof BigInteger value) {
			return new BigDecimal(value);
		}
		if (raw instanceof Long || raw instanceof Integer || raw instanceof Short || raw instanceof Byte) {
			return BigDecimal.valueOf(((Number) raw).longValue());
		}
		if (raw instanceof Double || raw instanceof Float) {
			double value = ((Number) raw).doubleValue();
			if (Double.isNaN(value) || Double.isInfinite(value)) {
				throw new IllegalArgumentException("value is not a decimal");
			}
			return BigDecimal.valueOf(value);
		}
		if (raw instanceof String value) {
			return new BigDecimal(value.trim());
		}
		throw new IllegalArgumentException("value is not a decimal");
	}

	private static LocalDate asDate(Object raw) {
		if (raw instanceof LocalDate value) {
			return value;
		}
		if (raw instanceof String value) {
			try {
				return LocalDate.parse(value.trim());
			}
			catch (DateTimeParseException ex) {
				throw new IllegalArgumentException("value is not a date");
			}
		}
		throw new IllegalArgumentException("value is not a date");
	}

	private static InvalidBusinessDataException invalid(AttributeDefinition attribute) {
		return new InvalidBusinessDataException(
				"Attribute " + attribute.name() + " must be a " + attribute.dataType());
	}

}
