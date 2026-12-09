package com.poc.extensibilityservice.web;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.poc.extensibilityservice.metadata.ObjectDefinition;
import com.poc.extensibilityservice.metadata.ObjectMetadataNotFoundException;
import com.poc.extensibilityservice.metadata.ObjectMetadataService;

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

	@ExceptionHandler(ObjectMetadataNotFoundException.class)
	public ProblemDetail notFound(ObjectMetadataNotFoundException ex) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
		problem.setTitle("Object metadata not found");
		return problem;
	}

}
