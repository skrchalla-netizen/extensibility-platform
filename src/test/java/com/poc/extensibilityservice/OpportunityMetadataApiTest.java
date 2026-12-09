package com.poc.extensibilityservice;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import com.poc.extensibilityservice.metadata.AttributeDefinition;
import com.poc.extensibilityservice.metadata.DataType;
import com.poc.extensibilityservice.metadata.ObjectMetadataService;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class OpportunityMetadataApiTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMetadataService objectMetadataService;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@BeforeEach
	void clearCustomizations() {
		this.jdbcTemplate.update("DELETE FROM customization");
	}

	@Test
	void getOpportunityReturnsBaseMetadata() throws Exception {
		this.mockMvc.perform(get("/metadata/objects/Opportunity"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.objectName").value("Opportunity"))
				.andExpect(jsonPath("$.displayLabel").value("Opportunity"))
				.andExpect(jsonPath("$.tableName").value("opportunity"))
				.andExpect(jsonPath("$.primaryKey").value("OpportunityId"))
				.andExpect(jsonPath("$.attributes.length()").value(5))
				.andExpect(jsonPath("$.attributes[0].name").value("OpportunityId"))
				.andExpect(jsonPath("$.attributes[0].columnName").value("opportunity_id"))
				.andExpect(jsonPath("$.attributes[0].dataType").value("LONG"))
				.andExpect(jsonPath("$.attributes[0].generated").value(true))
				.andExpect(jsonPath("$.attributes[1].name").value("Name"))
				.andExpect(jsonPath("$.attributes[1].generated").value(false))
				.andExpect(jsonPath("$.attributes[1].custom").value(false))
				.andExpect(jsonPath("$.extensionColumns.length()").value(9))
				.andExpect(jsonPath("$.extensionColumns[0].columnName").value("ext_str_001"))
				.andExpect(jsonPath("$.extensionColumns[0].dataType").value("STRING"));
	}

	@Test
	void getOpportunityIncludesPersistedCustomization() throws Exception {
		this.objectMetadataService.saveCustomization("Opportunity", new AttributeDefinition(
				"Priority",
				"ext_str_001",
				"Priority",
				DataType.STRING,
				false,
				false,
				true));

		this.mockMvc.perform(get("/metadata/objects/Opportunity"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.attributes.length()").value(6))
				.andExpect(jsonPath("$.attributes[5].name").value("Priority"))
				.andExpect(jsonPath("$.attributes[5].columnName").value("ext_str_001"))
				.andExpect(jsonPath("$.attributes[5].dataType").value("STRING"))
				.andExpect(jsonPath("$.attributes[5].custom").value(true));
	}

	@Test
	void unknownObjectIsNotFound() throws Exception {
		this.mockMvc.perform(get("/metadata/objects/Missing"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.detail").value("No metadata for object Missing"));
	}

}
