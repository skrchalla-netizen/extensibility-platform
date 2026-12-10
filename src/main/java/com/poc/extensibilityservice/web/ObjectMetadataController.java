package com.poc.extensibilityservice.web;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.poc.extensibilityservice.metadata.AttributeConflictException;
import com.poc.extensibilityservice.metadata.AttributeDefinition;
import com.poc.extensibilityservice.metadata.CreateAttributeRequest;
import com.poc.extensibilityservice.metadata.ObjectDefinition;
import com.poc.extensibilityservice.metadata.ObjectMetadataNotFoundException;
import com.poc.extensibilityservice.metadata.ObjectMetadataService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/metadata/objects")
public class ObjectMetadataController {

	private final ObjectMetadataService objectMetadataService;

	public ObjectMetadataController(ObjectMetadataService objectMetadataService) {
		this.objectMetadataService = objectMetadataService;
	}

	@GetMapping("/{objectName}")
	public ObjectDefinition get(@PathVariable String objectName) {
		return this.objectMetadataService.get(objectName);
	}

	@PostMapping("/{objectName}/attributes")
	@ResponseStatus(HttpStatus.CREATED)
	public AttributeDefinition createAttribute(@PathVariable String objectName,
			@Valid @RequestBody CreateAttributeRequest request) {
		return this.objectMetadataService.createAttribute(objectName, request);
	}

	@ExceptionHandler(ObjectMetadataNotFoundException.class)
	public ProblemDetail notFound(ObjectMetadataNotFoundException ex) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
		problem.setTitle("Object metadata not found");
		return problem;
	}

	@ExceptionHandler(AttributeConflictException.class)
	public ProblemDetail conflict(AttributeConflictException ex) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
		problem.setTitle("Attribute conflict");
		return problem;
	}

	@ExceptionHandler(IllegalArgumentException.class)
	public ProblemDetail invalidArgument(IllegalArgumentException ex) {
    		ProblemDetail problem = ProblemDetail.forStatusAndDetail(
            		HttpStatus.BAD_REQUEST, ex.getMessage());
    		problem.setTitle("Invalid request");
    		return problem;
	}

}
