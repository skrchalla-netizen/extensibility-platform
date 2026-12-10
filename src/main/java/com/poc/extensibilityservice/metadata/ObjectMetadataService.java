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

	private final ColumnAllocator columnAllocator;

	public ObjectMetadataService(BaseMetadataRepository baseMetadataRepository,
			CustomizationRepository customizationRepository, ColumnAllocator columnAllocator) {
		this.baseMetadataRepository = baseMetadataRepository;
		this.customizationRepository = customizationRepository;
		this.columnAllocator = columnAllocator;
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

	public AttributeDefinition createAttribute(String objectName, CreateAttributeRequest request) {
		ObjectDefinition base = this.baseMetadataRepository.load(objectName);
		List<AttributeDefinition> existing = new ArrayList<>(base.attributes());
		existing.addAll(this.customizationRepository.findByObjectName(objectName));
		boolean nameTaken = existing.stream()
				.anyMatch((attribute) -> attribute.name().equals(request.name()));
		if (nameTaken) {
			throw new AttributeConflictException("Attribute " + request.name() + " is already defined");
		}
		List<String> usedColumns = existing.stream().map(AttributeDefinition::columnName).toList();
		ExtensionColumn column = this.columnAllocator.allocate(request.dataType(), base.extensionColumns(),
				usedColumns);
		AttributeDefinition created = new AttributeDefinition(
				request.name(),
				column.columnName(),
				request.displayLabel(),
				request.dataType(),
				request.mandatory(),
				false,
				true);
		this.customizationRepository.insert(objectName, created);
		return created;
	}

}
