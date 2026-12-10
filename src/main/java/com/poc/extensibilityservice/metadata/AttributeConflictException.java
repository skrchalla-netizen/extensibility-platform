package com.poc.extensibilityservice.metadata;

/**
 * The requested custom attribute cannot be stored because a name is already
 * defined or no extension column of the requested type remains.
 */
public class AttributeConflictException extends RuntimeException {

	public AttributeConflictException(String message) {
		super(message);
	}

}
