package com.poc.extensibilityservice;

import com.jayway.jsonpath.JsonPath;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class BusinessDataApiTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@BeforeEach
	void clearRows() {
		this.jdbcTemplate.update("DELETE FROM opportunity");
		this.jdbcTemplate.update("DELETE FROM attribute_customization");
	}

	@Test
	void postCreatesARecordAndGetReturnsItByLogicalNames() throws Exception {
		MvcResult created = this.mockMvc.perform(post("/data/Opportunity")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "Name": "Acme expansion",
						  "Amount": 1250.5,
						  "Status": "Open",
						  "CloseDate": "2026-12-31"
						}
						"""))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.Name").value("Acme expansion"))
			.andExpect(jsonPath("$.Amount").value(1250.5))
			.andExpect(jsonPath("$.Status").value("Open"))
			.andExpect(jsonPath("$.CloseDate").value("2026-12-31"))
			.andExpect(jsonPath("$.OpportunityId").isNumber())
			.andExpect(jsonPath("$.name").doesNotExist())
			.andExpect(jsonPath("$.opportunity_id").doesNotExist())
			.andReturn();

		Number id = JsonPath.read(created.getResponse().getContentAsString(), "$.OpportunityId");

		this.mockMvc.perform(get("/data/Opportunity/{id}", id))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.OpportunityId").value(id.longValue()))
			.andExpect(jsonPath("$.Name").value("Acme expansion"))
			.andExpect(jsonPath("$.Amount").value(1250.5))
			.andExpect(jsonPath("$.Status").value("Open"))
			.andExpect(jsonPath("$.CloseDate").value("2026-12-31"));
	}

	@Test
	void postPersistsAllocatedCustomAttributesOnly() throws Exception {
		this.mockMvc.perform(post("/metadata/objects/Opportunity/attributes")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"name":"Priority","displayLabel":"Priority","dataType":"STRING","mandatory":true}
						"""))
			.andExpect(status().isCreated());
		this.mockMvc.perform(post("/metadata/objects/Opportunity/attributes")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"name":"Score","displayLabel":"Score","dataType":"DECIMAL","mandatory":false}
						"""))
			.andExpect(status().isCreated());

		MvcResult created = this.mockMvc.perform(post("/data/Opportunity")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{
						  "Name": "Northwind",
						  "Status": "Open",
						  "Priority_c": "High",
						  "Score_c": 8.5
						}
						"""))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.Priority_c").value("High"))
			.andExpect(jsonPath("$.Score_c").value(8.5))
			.andExpect(jsonPath("$.Amount").value(nullValue()))
			.andExpect(jsonPath("$.ext_str_001").doesNotExist())
			.andExpect(jsonPath("$.ext_num_001").doesNotExist())
			.andReturn();

		Number id = JsonPath.read(created.getResponse().getContentAsString(), "$.OpportunityId");
		String priority = this.jdbcTemplate.queryForObject(
				"SELECT ext_str_001 FROM opportunity WHERE opportunity_id = ?", String.class, id.longValue());
		String secondString = this.jdbcTemplate.queryForObject(
				"SELECT ext_str_002 FROM opportunity WHERE opportunity_id = ?", String.class, id.longValue());
		assertEquals("High", priority);
		assertNull(secondString);

		this.mockMvc.perform(get("/data/Opportunity/{id}", id))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.Priority_c").value("High"))
			.andExpect(jsonPath("$.Score_c").value(8.5));
	}

	@Test
	void postRejectsUnknownMandatoryGeneratedAndMistypedValues() throws Exception {
		this.mockMvc.perform(post("/data/Opportunity")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"Name":"Acme","Status":"Open","NotAField":"x"}
						"""))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.title").value("Invalid business data"))
			.andExpect(jsonPath("$.detail").value("Unknown attribute NotAField"));

		this.mockMvc.perform(post("/data/Opportunity")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"Status":"Open"}
						"""))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail").value("Attribute Name is mandatory"));

		this.mockMvc.perform(post("/data/Opportunity")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"OpportunityId":10,"Name":"Acme","Status":"Open"}
						"""))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail").value("Attribute OpportunityId is generated and cannot be supplied"));

		this.mockMvc.perform(post("/data/Opportunity")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"Name":"Acme","Status":"Open","Amount":"lots","CloseDate":"yesterday"}
						"""))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail").value("Attribute Amount must be a DECIMAL"));

		this.mockMvc.perform(post("/data/Opportunity")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"Name":"Acme","Status":"Open","CloseDate":"yesterday"}
						"""))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail").value("Attribute CloseDate must be a DATE"));

		Integer rows = this.jdbcTemplate.queryForObject("SELECT COUNT(*) FROM opportunity", Integer.class);
		assertEquals(0, rows);
	}

	@Test
	void missingRecordsAndObjectsReturnNotFound() throws Exception {
		this.mockMvc.perform(get("/data/Opportunity/999999"))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.title").value("Business record not found"))
			.andExpect(jsonPath("$.detail").value("No Opportunity record 999999"));

		this.mockMvc.perform(get("/data/Opportunity/abc"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail").value("Attribute OpportunityId must be a LONG"));

		this.mockMvc.perform(get("/data/NotAnObject/1"))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.title").value("Object metadata not found"))
			.andExpect(jsonPath("$.detail").value("No metadata for object NotAnObject"));

		this.mockMvc.perform(post("/data/NotAnObject")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"Name":"Acme"}
						"""))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.detail").value("No metadata for object NotAnObject"));
	}

	@Test
	void postRequiresAMandatoryCustomAttribute() throws Exception {
		this.mockMvc.perform(post("/metadata/objects/Opportunity/attributes")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"name":"Region","displayLabel":"Region","dataType":"STRING","mandatory":true}
						"""))
			.andExpect(status().isCreated());

		this.mockMvc.perform(post("/data/Opportunity")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"Name":"Acme","Status":"Open"}
						"""))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail").value("Attribute Region_c is mandatory"));
	}

}
