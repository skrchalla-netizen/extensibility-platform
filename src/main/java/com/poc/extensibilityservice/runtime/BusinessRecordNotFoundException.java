package com.poc.extensibilityservice.runtime;

/**
 * The object exists, but no row has the requested primary key.
 */
public class BusinessRecordNotFoundException extends RuntimeException {

	public BusinessRecordNotFoundException(String objectName, Object id) {
		super("No " + objectName + " record " + id);
	}

}
