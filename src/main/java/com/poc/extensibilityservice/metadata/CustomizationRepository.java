package com.poc.extensibilityservice.metadata;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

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

	@Transactional
	public void save(String objectName, AttributeDefinition attribute) {
		int updated = this.jdbcTemplate.update("""
				UPDATE attribute_customization
				SET column_name = ?, display_label = ?, data_type = ?, mandatory = ?
				WHERE object_name = ? AND attribute_name = ?
				""",
				attribute.columnName(),
				attribute.displayLabel(),
				attribute.dataType().name(),
				attribute.mandatory(),
				objectName,
				attribute.name());
		if (updated == 0) {
			this.jdbcTemplate.update("""
					INSERT INTO attribute_customization
						(object_name, attribute_name, column_name, display_label, data_type, mandatory)
					VALUES (?, ?, ?, ?, ?, ?)
					""",
					objectName,
					attribute.name(),
					attribute.columnName(),
					attribute.displayLabel(),
					attribute.dataType().name(),
					attribute.mandatory());
		}
	}

}
