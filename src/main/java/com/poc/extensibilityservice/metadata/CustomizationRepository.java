package com.poc.extensibilityservice.metadata;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Reads and persists custom attribute metadata in PostgreSQL.
 * Standard attributes stay in the base JSON documents.
 */
@Repository
public class CustomizationRepository {

	private final JdbcTemplate jdbcTemplate;

	public CustomizationRepository(JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	public List<AttributeDefinition> findByObjectName(String objectName) {
		return this.jdbcTemplate.query("""
				SELECT attribute_name, column_name, display_label, data_type, mandatory
				FROM attribute_customization
				WHERE object_name = ?
				ORDER BY attribute_name
				""", (rs, rowNum) -> new AttributeDefinition(
				rs.getString("attribute_name"),
				rs.getString("column_name"),
				rs.getString("display_label"),
				DataType.valueOf(rs.getString("data_type")),
				rs.getBoolean("mandatory"),
				false,
				true), objectName);
	}

	public void insert(String objectName, AttributeDefinition attribute) {
		this.jdbcTemplate.update("""
				INSERT INTO attribute_customization
					(object_name, attribute_name, display_label, data_type, column_name, mandatory)
				VALUES (?, ?, ?, ?, ?, ?)
				""",
				objectName,
				attribute.name(),
				attribute.displayLabel(),
				attribute.dataType().name(),
				attribute.columnName(),
				attribute.mandatory());
	}

}
