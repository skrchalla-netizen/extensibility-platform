package com.poc.extensibilityservice.metadata;

/**
 * A physical column reserved for a custom attribute of one logical type.
 */
public record ExtensionColumn(String columnName, DataType dataType) {
}
