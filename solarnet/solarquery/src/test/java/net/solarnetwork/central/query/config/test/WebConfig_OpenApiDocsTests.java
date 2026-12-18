/* ==================================================================
 * WebConfig_OpenApiDocsTests.java - 17/12/2026 2:30:00 pm
 *
 * Copyright 2026 SolarNetwork.net Dev Team
 *
 * This program is free software; you can redistribute it and/or
 * modify it under the terms of the GNU General Public License as
 * published by the Free Software Foundation; either version 2 of
 * the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program; if not, write to the Free Software
 * Foundation, Inc., 59 Temple Place, Suite 330, Boston, MA
 * 02111-1307 USA
 * ==================================================================
 */

package net.solarnetwork.central.query.config.test;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import net.solarnetwork.central.test.AbstractJUnit5CentralTransactionalTest;
import net.solarnetwork.central.web.OpenApiDocsController;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * Test cases for the OpenAPI document the app serves at {@code /api-docs}.
 *
 * <p>
 * The app serves a copy of the document Springdoc generates in the tests, at
 * {@code /api-docs/generated}, from
 * {@code src/main/resources/openapi/api-docs.json}. The
 * {@link #documentUpToDate()} test fails when the copy differs from the
 * generated document; run it with the {@code openapi.update} system property
 * set to {@code true} to write the generated document to the copy instead:
 * </p>
 *
 * <pre>{@code
 * ./gradlew :solarapp-query:test --tests '*.WebConfig_OpenApiDocsTests' -Popenapi.update=true
 * }</pre>
 *
 * @author matt
 * @version 1.0
 */
@SpringBootTest
@AutoConfigureMockMvc
public class WebConfig_OpenApiDocsTests extends AbstractJUnit5CentralTransactionalTest {

	/** The system property that writes the generated document to the copy. */
	public static final String UPDATE_PROPERTY = "openapi.update";

	/** The path of the document Springdoc generates in the tests. */
	public static final String GENERATED_PATH = OpenApiDocsController.DEFAULT_PATH + "/generated";

	/** The copy of the document the app serves, under the module directory. */
	private static final Path DOCUMENT_FILE = Path.of("src/main/resources",
			OpenApiDocsController.DEFAULT_RESOURCE_PATH);

	/** The most differences to list when the copy is out of date. */
	private static final int MAX_DIFFERENCES = 20;

	private static final JsonMapper MAPPER = JsonMapper.builder()
			.enable(SerializationFeature.INDENT_OUTPUT).build();

	private static final Logger log = LoggerFactory.getLogger(WebConfig_OpenApiDocsTests.class);

	@Autowired
	private MockMvc mvc;

	private String generatedDocument() throws Exception {
		// @formatter:off
		return mvc.perform(get(GENERATED_PATH)
				.accept(MediaType.APPLICATION_JSON))
			.andExpect(status().isOk())
			.andReturn()
			.getResponse()
			.getContentAsString(UTF_8)
			;
		// @formatter:on
	}

	@Test
	public void documentUpToDate() throws Exception {
		// GIVEN
		final JsonNode generated = MAPPER.readTree(generatedDocument());

		if ( Boolean.getBoolean(UPDATE_PROPERTY) ) {
			Files.createDirectories(DOCUMENT_FILE.getParent());
			Files.writeString(DOCUMENT_FILE, MAPPER.writeValueAsString(generated) + "\n", UTF_8);
			log.info("Wrote the generated OpenAPI document to {}", DOCUMENT_FILE.toAbsolutePath());
			return;
		}

		// WHEN
		final String served = mvc.perform(get(OpenApiDocsController.DEFAULT_PATH)).andReturn()
				.getResponse().getContentAsString(UTF_8);

		// THEN
		final List<String> differences = new ArrayList<>();
		difference("", MAPPER.readTree(served), generated, differences);
		// @formatter:off
		then(differences)
			.as("""
					The served OpenAPI document %s matches the one Springdoc generates; \
					to update it run \
					./gradlew :solarapp-query:test --tests '*.WebConfig_OpenApiDocsTests' \
					-Popenapi.update=true""", DOCUMENT_FILE)
			.isEmpty()
			;
		// @formatter:on
	}

	/**
	 * Collect the paths where two JSON trees differ.
	 *
	 * <p>
	 * Objects are compared without regard to property order, and arrays in
	 * order.
	 * </p>
	 *
	 * @param path
	 *        the JSON pointer of the nodes
	 * @param actual
	 *        the served node
	 * @param expected
	 *        the generated node
	 * @param out
	 *        the differences found
	 */
	private static void difference(String path, JsonNode actual, JsonNode expected, List<String> out) {
		if ( out.size() >= MAX_DIFFERENCES || actual.equals(expected) ) {
			return;
		}
		if ( actual.isObject() && expected.isObject() ) {
			Set<String> names = new LinkedHashSet<>();
			for ( Map.Entry<String, JsonNode> e : expected.properties() ) {
				names.add(e.getKey());
			}
			for ( Map.Entry<String, JsonNode> e : actual.properties() ) {
				names.add(e.getKey());
			}
			for ( String name : names ) {
				String p = path + "/" + name.replace("~", "~0").replace("/", "~1");
				if ( !actual.has(name) ) {
					out.add(p + ": missing from the served document");
				} else if ( !expected.has(name) ) {
					out.add(p + ": not in the generated document");
				} else {
					difference(p, actual.get(name), expected.get(name), out);
				}
				if ( out.size() >= MAX_DIFFERENCES ) {
					return;
				}
			}
		} else if ( actual.isArray() && expected.isArray() ) {
			int len = Math.max(actual.size(), expected.size());
			for ( int i = 0; i < len && out.size() < MAX_DIFFERENCES; i++ ) {
				String p = path + "/" + i;
				if ( i >= actual.size() ) {
					out.add(p + ": missing from the served document");
				} else if ( i >= expected.size() ) {
					out.add(p + ": not in the generated document");
				} else {
					difference(p, actual.get(i), expected.get(i), out);
				}
			}
		} else {
			out.add(path + ": served " + abbreviate(actual) + ", generated " + abbreviate(expected));
		}
	}

	private static String abbreviate(JsonNode node) {
		String s = node.toString();
		return (s.length() > 80 ? s.substring(0, 77) + "..." : s);
	}

	@Test
	public void apiDocs() throws Exception {
		// WHEN
		// @formatter:off
		MockHttpServletResponse res = mvc.perform(get(OpenApiDocsController.DEFAULT_PATH)
				.header(HttpHeaders.ORIGIN, "https://go.solarnetwork.net"))
			.andReturn()
			.getResponse()
			;

		// THEN
		then(res)
			.as("Served without a token")
			.returns(200, from(MockHttpServletResponse::getStatus))
			.as("JSON")
			.returns(MediaType.APPLICATION_JSON_VALUE, from(MockHttpServletResponse::getContentType))
			.as("Readable from other origins, for API explorer sites")
			.returns("*", from(r -> r.getHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN)))
			.as("Clients revalidate a cached copy")
			.returns("no-cache", from(r -> r.getHeader(HttpHeaders.CACHE_CONTROL)))
			.as("Weak entity tag provided, so the server can compress the response")
			.satisfies(r -> then(r.getHeader(HttpHeaders.ETAG)).startsWith("W/\"").hasSizeGreaterThan(4))
			;
		then(MAPPER.readTree(res.getContentAsString(UTF_8)).path("openapi").asString(""))
			.as("An OpenAPI document")
			.startsWith("3.")
			;
		// @formatter:on
	}

	@Test
	public void apiDocs_notModified() throws Exception {
		// GIVEN
		String etag = mvc.perform(get(OpenApiDocsController.DEFAULT_PATH)).andReturn().getResponse()
				.getHeader(HttpHeaders.ETAG);

		// WHEN
		// @formatter:off
		MockHttpServletResponse res = mvc.perform(get(OpenApiDocsController.DEFAULT_PATH)
				.header(HttpHeaders.IF_NONE_MATCH, etag))
			.andReturn()
			.getResponse()
			;

		// THEN
		then(res)
			.as("Not modified")
			.returns(304, from(MockHttpServletResponse::getStatus))
			;
		then(res.getContentAsByteArray())
			.as("No body")
			.isEmpty()
			;
		// @formatter:on
	}

	@Test
	public void apiDocsYaml_notServed() throws Exception {
		// WHEN
		int status = mvc.perform(get(OpenApiDocsController.DEFAULT_PATH + ".yaml")).andReturn()
				.getResponse().getStatus();

		// THEN
		// @formatter:off
		then(status)
			.as("No YAML document")
			.isNotEqualTo(200)
			;
		// @formatter:on
	}

}
