package com.poc.extensibilityservice.runtime;

import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.poc.extensibilityservice.metadata.AttributeDefinition;
import com.poc.extensibilityservice.metadata.ObjectDefinition;
import com.poc.extensibilityservice.metadata.ObjectMetadataService;

/**
 * Creates and reads business records through the effective object definition.
 */
@Service
public class BusinessDataService {

	private final ObjectMetadataService objectMetadataService;

	private final BusinessDataValidator businessDataValidator;

	private final BusinessDataRepository businessDataRepository;

	public BusinessDataService(ObjectMetadataService objectMetadataService,
			BusinessDataValidator businessDataValidator, BusinessDataRepository businessDataRepository) {
		this.objectMetadataService = objectMetadataService;
		this.businessDataValidator = businessDataValidator;
		this.businessDataRepository = businessDataRepository;
	}

	@Transactional
	public Map<String, Object> create(String objectName, Map<String, Object> values) {
		ObjectDefinition definition = this.objectMetadataService.get(objectName);
		Map<String, Object> normalized = this.businessDataValidator.validateForCreate(definition, values);
		Object id = this.businessDataRepository.insert(definition, normalized);
		return this.businessDataRepository.findById(definition, id)
				.orElseThrow(() -> new IllegalStateException(
						"Inserted " + objectName + " record " + id + " could not be read"));
	}
	@Transactional(readOnly = true)
	public Map<String, Object> get(String objectName, String id) {
		ObjectDefinition definition = this.objectMetadataService.get(objectName);
		AttributeDefinition primaryKey = primaryKey(definition);
		Object typedId = this.businessDataValidator.normalize(primaryKey, id);
		return this.businessDataRepository.findById(definition, typedId)
				.orElseThrow(() -> new BusinessRecordNotFoundException(objectName, typedId));
	}

	private static AttributeDefinition primaryKey(ObjectDefinition definition) {
		for (AttributeDefinition attribute : definition.attributes()) {
			if (attribute.name().equals(definition.primaryKey())) {
				return attribute;
			}
		}
		throw new IllegalStateException(
				"Object " + definition.objectName() + " has no attribute named " + definition.primaryKey());
	}

}
