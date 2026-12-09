package com.poc.extensibilityservice.metadata;

/**
 * A logical attribute and the physical column that stores it.
 * {@code generated} and {@code custom} default to false when omitted from base metadata JSON.
 */
public record AttributeDefinition(
		String name,
		String columnName,
		String displayLabel,
		DataType dataType,
		boolean mandatory,
		boolean generated,
		boolean custom) {
}
