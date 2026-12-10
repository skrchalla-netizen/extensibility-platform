package com.poc.extensibilityservice.runtime;

import java.sql.Connection;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.poc.extensibilityservice.metadata.AttributeDefinition;
import com.poc.extensibilityservice.metadata.ObjectDefinition;

/**
 * Inserts and loads business rows described by an object definition.
 * Table and column identifiers come from validated metadata. Values are JDBC parameters.
 */
@Repository
public class BusinessDataRepository {

	private static final Pattern IDENTIFIER = Pattern.compile("[A-Za-z_][A-Za-z0-9_]*");

	private final JdbcTemplate jdbcTemplate;

	private final boolean postgresql;

	public BusinessDataRepository(JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
		this.postgresql = Boolean.TRUE.equals(jdbcTemplate.execute((Connection connection) ->
				"PostgreSQL".equals(connection.getMetaData().getDatabaseProductName())));
	}

	public Object insert(ObjectDefinition definition, Map<String, Object> values) {
		List<AttributeDefinition> attributes = selectable(definition);
		AttributeDefinition primaryKey = primaryKey(definition, attributes);
		List<AttributeDefinition> columns = new ArrayList<>();
		List<Object> args = new ArrayList<>();
		for (AttributeDefinition attribute : attributes) {
			if (!values.containsKey(attribute.name())) {
				continue;
			}
			if (attribute.generated()) {
				throw new IllegalArgumentException(
						"Generated attribute " + attribute.name() + " cannot be inserted");
			}
			columns.add(attribute);
			args.add(values.get(attribute.name()));
		}
		if (columns.size() != values.size()) {
			throw new IllegalArgumentException(
					"Values contain attributes that are not part of " + definition.objectName());
		}
		String sql = insertSql(definition, primaryKey, columns);
		Object id = this.jdbcTemplate.query(sql, (ResultSet rs) -> {
			if (!rs.next()) {
				throw new IllegalStateException(
						"Insert did not return a primary key for " + definition.objectName());
			}
			return read(rs, primaryKey, 1);
		}, args.toArray());
		if (id == null) {
			throw new IllegalStateException("Insert did not return a primary key for " + definition.objectName());
		}
		return id;
	}

	public Optional<Map<String, Object>> findById(ObjectDefinition definition, Object id) {
		List<AttributeDefinition> attributes = selectable(definition);
		AttributeDefinition primaryKey = primaryKey(definition, attributes);
		String sql = "SELECT " + columnList(definition, attributes)
				+ " FROM " + quote(definition.tableName())
				+ " WHERE " + quotedColumn(definition, primaryKey) + " = ?";
		List<Map<String, Object>> rows = this.jdbcTemplate.query(sql,
				(rs, rowNum) -> mapRow(rs, attributes), id);
		if (rows.isEmpty()) {
			return Optional.empty();
		}
		return Optional.of(rows.get(0));
	}

	private String insertSql(ObjectDefinition definition, AttributeDefinition primaryKey,
			List<AttributeDefinition> columns) {
		String table = quote(definition.tableName());
		String key = quotedColumn(definition, primaryKey);
		String insert;
		if (columns.isEmpty()) {
			insert = "INSERT INTO " + table + " DEFAULT VALUES";
		}
		else {
			String placeholders = String.join(", ", Collections.nCopies(columns.size(), "?"));
			insert = "INSERT INTO " + table + " (" + columnList(definition, columns) + ") VALUES (" + placeholders
					+ ")";
		}
		// PostgreSQL returns the generated key with RETURNING. H2, used by tests, has no
		// RETURNING clause and exposes the same inserted row through FINAL TABLE.
		if (this.postgresql) {
			return insert + " RETURNING " + key;
		}
		return "SELECT " + key + " FROM FINAL TABLE (" + insert + ")";
	}

	private static String columnList(ObjectDefinition definition, List<AttributeDefinition> attributes) {
		StringBuilder columns = new StringBuilder();
		for (AttributeDefinition attribute : attributes) {
			if (!columns.isEmpty()) {
				columns.append(", ");
			}
			columns.append(quotedColumn(definition, attribute));
		}
		return columns.toString();
	}

	private Map<String, Object> mapRow(ResultSet rs, List<AttributeDefinition> attributes) throws SQLException {
		Map<String, Object> row = new LinkedHashMap<>();
		for (int i = 0; i < attributes.size(); i++) {
			AttributeDefinition attribute = attributes.get(i);
			row.put(attribute.name(), read(rs, attribute, i + 1));
		}
		return row;
	}

	private static Object read(ResultSet rs, AttributeDefinition attribute, int index) throws SQLException {
		return switch (attribute.dataType()) {
			case STRING -> rs.getString(index);
			case LONG -> {
				long value = rs.getLong(index);
				yield rs.wasNull() ? null : value;
			}
			case DECIMAL -> rs.getBigDecimal(index);
			case DATE -> {
				Date value = rs.getDate(index);
				yield value == null ? null : value.toLocalDate();
			}
		};
	}

	private static List<AttributeDefinition> selectable(ObjectDefinition definition) {
		List<AttributeDefinition> attributes = new ArrayList<>();
		for (AttributeDefinition attribute : definition.attributes()) {
			quotedColumn(definition, attribute);
			attributes.add(attribute);
		}
		return List.copyOf(attributes);
	}

	private static AttributeDefinition primaryKey(ObjectDefinition definition, List<AttributeDefinition> attributes) {
		for (AttributeDefinition attribute : attributes) {
			if (attribute.name().equals(definition.primaryKey())) {
				return attribute;
			}
		}
		throw new IllegalStateException(
				"Object " + definition.objectName() + " has no attribute named " + definition.primaryKey());
	}

	private static String quotedColumn(ObjectDefinition definition, AttributeDefinition attribute) {
		if (attribute.custom()) {
			boolean allocated = definition.extensionColumns().stream()
					.anyMatch((column) -> column.columnName().equals(attribute.columnName())
							&& column.dataType() == attribute.dataType());
			if (!allocated) {
				throw new IllegalStateException("Custom attribute " + attribute.name()
						+ " is not allocated to an extension column");
			}
		}
		return quote(attribute.columnName());
	}

	private static String quote(String identifier) {
		if (identifier == null || !IDENTIFIER.matcher(identifier).matches()) {
			throw new IllegalStateException("Metadata identifier is not a valid SQL name");
		}
		return "\"" + identifier + "\"";
	}

}
