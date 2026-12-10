package com.poc.extensibilityservice.web;

import java.util.Map;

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

import com.poc.extensibilityservice.metadata.ObjectMetadataNotFoundException;
import com.poc.extensibilityservice.runtime.BusinessDataService;
import com.poc.extensibilityservice.runtime.BusinessRecordNotFoundException;
import com.poc.extensibilityservice.runtime.InvalidBusinessDataException;

@RestController
@RequestMapping("/data")
public class BusinessDataController {

	private final BusinessDataService businessDataService;

	public BusinessDataController(BusinessDataService businessDataService) {
		this.businessDataService = businessDataService;
	}

	@PostMapping("/{objectName}")
	@ResponseStatus(HttpStatus.CREATED)
	public Map<String, Object> create(@PathVariable String objectName, @RequestBody Map<String, Object> values) {
		return this.businessDataService.create(objectName, values);
	}

	@GetMapping("/{objectName}/{id}")
	public Map<String, Object> get(@PathVariable String objectName, @PathVariable String id) {
		return this.businessDataService.get(objectName, id);
	}

	@ExceptionHandler(InvalidBusinessDataException.class)
	public ProblemDetail invalid(InvalidBusinessDataException ex) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
		problem.setTitle("Invalid business data");
		return problem;
	}

	@ExceptionHandler(BusinessRecordNotFoundException.class)
	public ProblemDetail recordNotFound(BusinessRecordNotFoundException ex) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
		problem.setTitle("Business record not found");
		return problem;
	}

	@ExceptionHandler(ObjectMetadataNotFoundException.class)
	public ProblemDetail objectNotFound(ObjectMetadataNotFoundException ex) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
		problem.setTitle("Object metadata not found");
		return problem;
	}

}
