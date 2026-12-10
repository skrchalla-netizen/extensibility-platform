package com.poc.extensibilityservice.metadata;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Body of a request to add one custom attribute.
 * The physical column is chosen by {@link ColumnAllocator}, not the caller.
 */
public record CreateAttributeRequest(
		@NotBlank String name,
		@NotBlank String displayLabel,
		@NotNull DataType dataType,
		boolean mandatory) {
}
