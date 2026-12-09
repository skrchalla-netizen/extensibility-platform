package com.poc.extensibilityservice.metadata;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

/**
 * Combines the shipped object definition with custom attributes stored in PostgreSQL.
 */
@Service
public class ObjectMetadataService {

	private final BaseMetadataRepository baseMetadataRepository;

	private final CustomizationRepository customizationRepository;

	public ObjectMetadataService(BaseMetadataRepository baseMetadataRepository,
			CustomizationRepository customizationRepository) {
		this.baseMetadataRepository = baseMetadataRepository;
		this.customizationRepository = customizationRepository;
	}

	public ObjectDefinition get(String objectName) {
		ObjectDefinition base = this.baseMetadataRepository.load(objectName);
		List<AttributeDefinition> attributes = new ArrayList<>(base.attributes());
		attributes.addAll(this.customizationRepository.findByObjectName(objectName));
		return new ObjectDefinition(
				base.objectName(),
				base.displayLabel(),
				base.tableName(),
				base.primaryKey(),
				List.copyOf(attributes),
				base.extensionColumns());
	}

	public void saveCustomization(String objectName, AttributeDefinition customization) {
		if (!customization.custom()) {
			throw new IllegalArgumentException("Only custom attributes can be stored as customizations");
		}
		ObjectDefinition base = this.baseMetadataRepository.load(objectName);
		boolean columnMatches = base.extensionColumns().stream()
				.anyMatch((column) -> column.columnName().equals(customization.columnName())
						&& column.dataType() == customization.dataType());
		if (!columnMatches) {
			throw new IllegalArgumentException("Column " + customization.columnName()
					+ " is not an extension column of type " + customization.dataType());
		}
		boolean nameTaken = base.attributes().stream()
				.anyMatch((attribute) -> attribute.name().equals(customization.name()));
		if (nameTaken) {
			throw new IllegalArgumentException("Attribute " + customization.name() + " is already defined");
		}
		boolean columnTaken = this.customizationRepository.findByObjectName(objectName).stream()
				.anyMatch((attribute) -> attribute.columnName().equals(customization.columnName())
						&& !attribute.name().equals(customization.name()));
		if (columnTaken) {
			throw new IllegalArgumentException("Extension column " + customization.columnName() + " is already assigned");
		}
		this.customizationRepository.save(objectName, customization);
	}

}
