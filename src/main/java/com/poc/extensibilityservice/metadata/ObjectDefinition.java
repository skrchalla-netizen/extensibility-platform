package com.poc.extensibilityservice.metadata;

import java.util.List;

/**
 * Complete metadata for one business object: identity, standard attributes,
 * and the extension columns available for customizations.
 */
public record ObjectDefinition(
		String objectName,
		String displayLabel,
		String tableName,
		String primaryKey,
		List<AttributeDefinition> attributes,
		List<ExtensionColumn> extensionColumns) {
}
