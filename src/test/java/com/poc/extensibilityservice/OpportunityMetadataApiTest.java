package com.poc.extensibilityservice;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class OpportunityMetadataApiTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@BeforeEach
	void clearCustomizations() {
		this.jdbcTemplate.update("DELETE FROM attribute_customization");
	}

	@Test
	void getReturnsBaseOpportunityMetadata() throws Exception {
		this.mockMvc.perform(get("/metadata/objects/Opportunity"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.objectName").value("Opportunity"))
			.andExpect(jsonPath("$.tableName").value("opportunity"))
			.andExpect(jsonPath("$.primaryKey").value("OpportunityId"))
			.andExpect(jsonPath("$.attributes[?(@.name=='OpportunityId')].columnName").value("opportunity_id"))
			.andExpect(jsonPath("$.attributes[?(@.name=='OpportunityId')].generated").value(true))
			.andExpect(jsonPath("$.attributes[?(@.name=='Name')].custom").value(false))
			.andExpect(jsonPath("$.extensionColumns[?(@.columnName=='ext_str_001')].dataType").value("STRING"));
	}

	@Test
	void postAllocatesAnExtensionColumnAndGetIncludesIt() throws Exception {
		this.mockMvc.perform(post("/metadata/objects/Opportunity/attributes")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"name":"Priority","displayLabel":"Priority","dataType":"STRING","mandatory":false}
						"""))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.name").value("Priority_c"))
			.andExpect(jsonPath("$.columnName").value("ext_str_001"))
			.andExpect(jsonPath("$.displayLabel").value("Priority"))
			.andExpect(jsonPath("$.dataType").value("STRING"))
			.andExpect(jsonPath("$.mandatory").value(false))
			.andExpect(jsonPath("$.generated").value(false))
			.andExpect(jsonPath("$.custom").value(true));

		this.mockMvc.perform(post("/metadata/objects/Opportunity/attributes")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"name":"Region","displayLabel":"Region","dataType":"STRING","mandatory":true}
						"""))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.columnName").value("ext_str_002"));

		this.mockMvc.perform(post("/metadata/objects/Opportunity/attributes")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"name":"Score","displayLabel":"Score","dataType":"DECIMAL","mandatory":false}
						"""))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.columnName").value("ext_num_001"));

		this.mockMvc.perform(get("/metadata/objects/Opportunity"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.attributes[?(@.name=='Priority_c')].columnName").value("ext_str_001"))
			.andExpect(jsonPath("$.attributes[?(@.name=='Region_c')].mandatory").value(true))
			.andExpect(jsonPath("$.attributes[?(@.name=='Score_c')].dataType").value("DECIMAL"));
	}

	@Test
	void postSuffixesCustomNamesAndRejectsDuplicates() throws Exception {
		this.mockMvc.perform(post("/metadata/objects/Opportunity/attributes")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"name":"Amount","displayLabel":"Amount","dataType":"DECIMAL","mandatory":false}
						"""))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.name").value("Amount_c"));

		this.mockMvc.perform(post("/metadata/objects/Opportunity/attributes")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"name":"Priority","displayLabel":"Priority","dataType":"STRING","mandatory":false}
						"""))
			.andExpect(status().isCreated());

		this.mockMvc.perform(post("/metadata/objects/Opportunity/attributes")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"name":"Priority","displayLabel":"Priority again","dataType":"STRING","mandatory":false}
						"""))
			.andExpect(status().isConflict());
	}

	@Test
	void postRejectsWhenNoExtensionColumnOfThatTypeRemains() throws Exception {
		postAttribute("TextOne", "STRING");
		postAttribute("TextTwo", "STRING");
		postAttribute("TextThree", "STRING");

		this.mockMvc.perform(post("/metadata/objects/Opportunity/attributes")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"name":"TextFour","displayLabel":"Text Four","dataType":"STRING","mandatory":false}
						"""))
			.andExpect(status().isConflict());
	}

	@Test
	void unknownObjectReturnsNotFound() throws Exception {
		this.mockMvc.perform(get("/metadata/objects/NotAnObject"))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.detail").value("No metadata for object NotAnObject"));
	}

	private void postAttribute(String name, String dataType) throws Exception {
		this.mockMvc.perform(post("/metadata/objects/Opportunity/attributes")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"name":"%s","displayLabel":"%s","dataType":"%s","mandatory":false}
						""".formatted(name, name, dataType)))
			.andExpect(status().isCreated());
	}

}
