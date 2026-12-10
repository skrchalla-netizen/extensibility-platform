package com.poc.extensibilityservice.metadata;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Component;

/**
 * Assigns the first unused extension column whose logical type matches the request.
 * Column order is the order declared on the object definition.
 */
@Component
public class ColumnAllocator {

	public ExtensionColumn allocate(DataType dataType, List<ExtensionColumn> extensionColumns,
			Collection<String> usedColumnNames) {
		Set<String> used = new HashSet<>(usedColumnNames);
		return extensionColumns.stream()
				.filter((column) -> column.dataType() == dataType && !used.contains(column.columnName()))
				.findFirst()
				.orElseThrow(() -> new AttributeConflictException(
						"No extension column is available for type " + dataType));
	}

}
