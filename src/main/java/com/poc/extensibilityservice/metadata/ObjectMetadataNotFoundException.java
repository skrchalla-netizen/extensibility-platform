package com.poc.extensibilityservice.metadata;

public class ObjectMetadataNotFoundException extends RuntimeException {

	public ObjectMetadataNotFoundException(String objectName) {
		super("No metadata for object " + objectName);
	}

}
