package com.poc.extensibilityservice.metadata;

import java.io.IOException;
import java.io.InputStream;
import java.util.regex.Pattern;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Repository;

import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * Loads the shipped object definition for a business object from
 * {@code classpath:metadata/<objectName>.json}.
 */
@Repository
public class BaseMetadataRepository {

	private static final Pattern OBJECT_NAME = Pattern.compile("[A-Za-z][A-Za-z0-9_]*");

	private final JsonMapper jsonMapper = JsonMapper.builder()
			.disable(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES)
			.build();

	private final ResourceLoader resourceLoader;

	public BaseMetadataRepository(ResourceLoader resourceLoader) {
		this.resourceLoader = resourceLoader;
	}

	@Cacheable(cacheNames = "baseMetadata", key = "#objectName")
	public ObjectDefinition load(String objectName) {
		if (objectName == null || !OBJECT_NAME.matcher(objectName).matches()) {
			throw new ObjectMetadataNotFoundException(objectName);
		}
		Resource resource = this.resourceLoader.getResource("classpath:metadata/" + objectName + ".json");
		if (!resource.exists()) {
			throw new ObjectMetadataNotFoundException(objectName);
		}
		try (InputStream input = resource.getInputStream()) {
			ObjectDefinition definition = this.jsonMapper.readValue(input, ObjectDefinition.class);
			if (!objectName.equals(definition.objectName())) {
				throw new IllegalStateException(
						"Metadata file " + objectName + ".json declares object " + definition.objectName());
			}
			return definition;
		}
		catch (IOException ex) {
			throw new IllegalStateException("Unable to read metadata for " + objectName, ex);
		}
	}

}
