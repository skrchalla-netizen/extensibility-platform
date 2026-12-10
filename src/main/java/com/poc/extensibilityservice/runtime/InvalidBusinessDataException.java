package com.poc.extensibilityservice.runtime;

/**
 * The request does not match the effective object definition.
 */
public class InvalidBusinessDataException extends RuntimeException {

	public InvalidBusinessDataException(String message) {
		super(message);
	}

}
