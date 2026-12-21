/* ==================================================================
 * WebConfigTests.java - 16/09/2026 10:21:07 am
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

import static net.javacrumbs.jsonunit.assertj.JsonAssertions.JSON;
import static net.solarnetwork.central.web.SwaggerUtils.TOKEN_SECURITY_HTTP_SCHEME;
import static net.solarnetwork.central.web.SwaggerUtils.TOKEN_SECURITY_SCHEME_NAME;
import static org.assertj.core.api.BDDAssertions.then;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import net.solarnetwork.central.query.config.SpringdocConfig;
import net.solarnetwork.central.web.SwaggerUtils;
import net.solarnetwork.central.query.config.WebConfig;
import net.solarnetwork.central.test.AbstractJUnit5CentralTransactionalTest;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Test cases for the {@link WebConfig} class.
 *
 * @author matt
 * @version 1.1
 */
@SpringBootTest
@AutoConfigureMockMvc
public class WebConfigTests extends AbstractJUnit5CentralTransactionalTest {

	private static final String OTHER_ORIGIN = "https://other.example.com";

	/** The OpenAPI path item properties that are operations. */
	private static final Set<String> HTTP_METHODS = Set.of("get", "put", "post", "delete", "options",
			"head", "patch", "trace");

	@Autowired
	private MockMvc mvc;

	@Test
	public void cors_api_preflight() throws Exception {
		// @formatter:off
		mvc.perform(options("/api/v1/pub/datum/list")
				.header(HttpHeaders.ORIGIN, OTHER_ORIGIN)
				.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, HttpMethod.GET.name())
				.header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "authorization,x-sn-date")
			)
			.andExpect(status().isOk())
			.andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "*"))
			.andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS))
			;
		// @formatter:on
	}

	@Test
	public void cors_api_preflight_httpSignature() throws Exception {
		// GIVEN
		// a browser sending an RFC 9421 signed request preflights the signature fields,
		// none of which are CORS-safelisted
		// @formatter:off

		// WHEN
		// THEN
		mvc.perform(options("/api/v1/pub/datum/list")
				.header(HttpHeaders.ORIGIN, OTHER_ORIGIN)
				.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, HttpMethod.POST.name())
				.header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS,
						"signature-input,signature,content-digest,content-type")
			)
			.andExpect(status().isOk())
			.andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "*"))
			.andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_HEADERS,
					"signature-input, signature, content-digest, content-type"))
			;
		// @formatter:on
	}

	@Test
	public void cors_api_exposedHeaders() throws Exception {
		// GIVEN
		// a rejected signature is explained in X-SN-ErrorMessage, and Accept-Signature
		// says what an acceptable one must cover, so both have to be readable
		// @formatter:off

		// WHEN
		// THEN
		mvc.perform(options("/api/v1/pub/datum/list")
				.header(HttpHeaders.ORIGIN, OTHER_ORIGIN)
				.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, HttpMethod.GET.name())
				.header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "signature-input,signature")
			)
			.andExpect(status().isOk())
			.andExpect(header().string(HttpHeaders.ACCESS_CONTROL_EXPOSE_HEADERS,
					"Accept-Signature, X-SN-ErrorMessage"))
			;
		// @formatter:on
	}

	private String apiDocsJson() throws Exception {
		// @formatter:off
		return mvc.perform(get("/api-docs")
				.accept(MediaType.APPLICATION_JSON))
			.andExpect(status().isOk())
			.andReturn()
			.getResponse()
			.getContentAsString()
			;
		// @formatter:on
	}

	@Test
	public void apiDocs_json() throws Exception {
		// GIVEN
		// Springdoc returns the OpenAPI document as a byte[], which must be written as-is;
		// a JSON converter ordered ahead of the byte[] converter writes it as a Base64 string

		// WHEN
		String result = apiDocsJson();

		// THEN
		// @formatter:off
		then(result)
			.asInstanceOf(JSON)
			.as("OpenAPI document is a JSON object, not a Base64 string")
			.isObject()
			.containsKey("openapi")
			;
		// @formatter:on
	}

	@Test
	public void apiDocs_tokenSecurity() throws Exception {
		// WHEN
		String result = apiDocsJson();

		// THEN
		// @formatter:off
		then(result)
			.asInstanceOf(JSON)
			.as("Token security scheme declared")
			.node("components.securitySchemes." + TOKEN_SECURITY_SCHEME_NAME)
			.isObject()
			.containsEntry("type", "http")
			.containsEntry("scheme", TOKEN_SECURITY_HTTP_SCHEME)
			;
		// @formatter:on

		// map each "METHOD /path" to its security requirements, as JSON
		Map<String, String> opSecurity = new LinkedHashMap<>();
		JsonNode paths = JsonMapper.builder().build().readTree(result).path("paths");
		for ( Entry<String, JsonNode> path : paths.properties() ) {
			for ( Entry<String, JsonNode> op : path.getValue().properties() ) {
				if ( HTTP_METHODS.contains(op.getKey()) ) {
					JsonNode security = op.getValue().get("security");
					opSecurity.put(op.getKey().toUpperCase() + " " + path.getKey(),
							security != null ? security.toString() : null);
				}
			}
		}

		// @formatter:off
		then(opSecurity)
			.as("Secure-only methods and methods under both access paths documented")
			.containsKeys("GET /nodes", "GET /datum/list")
			.allSatisfy((op, security) -> {
				then(security)
					.as("%s accepts the token", op)
					.startsWith("[{\"%s\":[]}".formatted(TOKEN_SECURITY_SCHEME_NAME))
					;
			})
			;
		then(opSecurity.get("GET /nodes"))
			.as("Method only under /sec/ requires the token")
			.isEqualTo("[{\"%s\":[]}]".formatted(TOKEN_SECURITY_SCHEME_NAME))
			;
		then(opSecurity.get("GET /datum/list"))
			.as("Method under /sec/ and /pub/ has the token as optional")
			.isEqualTo("[{\"%s\":[]},{}]".formatted(TOKEN_SECURITY_SCHEME_NAME))
			;
		// @formatter:on
	}

	/**
	 * Map each "METHOD /path" of an OpenAPI document to its operation.
	 */
	private static Map<String, JsonNode> operations(JsonNode root) {
		Map<String, JsonNode> result = new LinkedHashMap<>();
		for ( Entry<String, JsonNode> path : root.path("paths").properties() ) {
			for ( Entry<String, JsonNode> op : path.getValue().properties() ) {
				if ( HTTP_METHODS.contains(op.getKey()) ) {
					result.put(op.getKey().toUpperCase() + " " + path.getKey(), op.getValue());
				}
			}
		}
		return result;
	}

	private static List<String> names(JsonNode params) {
		List<String> result = new ArrayList<>();
		for ( JsonNode p : params ) {
			result.add(p.path("name").asString());
		}
		return result;
	}

	@Test
	public void apiDocs_noTrailingSlashPaths() throws Exception {
		// GIVEN
		// several handlers map both "" and "/", like /api/v1/sec/nodes, documented as /nodes

		// WHEN
		JsonNode root = JsonMapper.builder().build().readTree(apiDocsJson());

		// THEN
		// @formatter:off
		then(root.path("paths").propertyNames())
			.as("Path mapped with and without a trailing slash documented")
			.contains("/nodes")
			.as("Trailing slash copies of paths removed")
			.noneMatch(path -> path.length() > 1 && path.endsWith("/"))
			;
		// @formatter:on
	}

	@Test
	public void apiDocs_parameters() throws Exception {
		// WHEN
		JsonNode root = JsonMapper.builder().build().readTree(apiDocsJson());
		Map<String, JsonNode> ops = operations(root);

		// THEN
		// @formatter:off
		then(ops)
			.as("Operations documented")
			.isNotEmpty()
			.allSatisfy((op, node) -> {
				for ( JsonNode p : node.path("parameters") ) {
					String name = p.path("name").asString();
					String in = p.path("in").asString();
					then(name)
						.as("%s criteria object exploded into its properties", op)
						.isNotEqualTo("criteria")
						;
					if ( "query".equals(in) ) {
						then(p.path("schema").has("$ref") || "object".equals(p.path("schema").path("type").asString()))
							.as("%s query parameter %s is not an object", op, name)
							.isFalse()
							;
					} else if ( "header".equals(in) ) {
						then(name.toLowerCase())
							.as("%s has no header parameter clients cannot use", op)
							.isNotIn("accept", "accept-encoding", "authorization", "content-type")
							;
					}
				}
			})
			;
		then(names(ops.get("GET /datum/stream/datum").path("parameters")))
			.as("Stream filter properties are query parameters")
			.contains("sourceId", "sourceIds", "startDate", "endDate")
			;
		then(ops.get("GET /datum/stream/datum").path("parameters"))
			.filteredOn(p -> "sourceIds".equals(p.path("name").asString()))
			.singleElement()
			.as("Array property is a repeated parameter")
			.satisfies(p -> {
				then(p.path("style").asString()).isEqualTo("form");
				then(p.path("explode").asBoolean()).isTrue();
			})
			;
		then(names(ops.get("GET /location").path("parameters")))
			.as("Nested object properties are query parameters with dotted names")
			.contains("location.country", "location.name")
			;
		then(root.path("components").path("schemas").propertyNames())
			.as("Schemas used only by exploded parameters removed")
			.doesNotContain("StreamDatumFilter", "AggregateGeneralNodeDatumFilter", "SortDescriptor")
			;
		// @formatter:on
	}

	private static List<String> serverUrls(JsonNode servers) {
		List<String> result = new ArrayList<>();
		for ( JsonNode s : servers ) {
			result.add(s.path("url").asString());
		}
		return result;
	}

	@Test
	public void apiDocs_accessPaths() throws Exception {
		// WHEN
		JsonNode root = JsonMapper.builder().build().readTree(apiDocsJson());
		Map<String, JsonNode> ops = operations(root);

		// THEN
		// @formatter:off
		then(root.path("servers"))
			.as("One server")
			.hasSize(1)
			;
		then(root.path("servers").path(0).path("url").asString())
			.as("Relative server URL ends in the access variable")
			.startsWith("/")
			.endsWith("/api/v1/{access}")
			;
		then(root.path("servers").path(0).path("variables").path("access").path("enum").toString())
			.as("Access variable is sec or pub")
			.isEqualTo("[\"sec\",\"pub\"]")
			;
		then(root.path("paths").propertyNames())
			.as("Paths documented without the access prefix")
			.contains("/datum/list", "/whoami", "/config")
			.noneMatch(path -> path.startsWith("/api/"))
			;
		then(ops.get("GET /datum/list").has("servers"))
			.as("Method under both access paths uses the document's server")
			.isFalse()
			;
		then(ops.get("GET /datum/list").path("operationId").asString())
			.as("Method under both access paths has the ID without a numeric suffix")
			.isEqualTo("datumList")
			;
		then(serverUrls(ops.get("GET /whoami").path("servers")))
			.as("Method only under /sec/ has its own secure server")
			.singleElement()
			.satisfies(url -> then(url).endsWith("/api/v1/sec"))
			;
		then(serverUrls(ops.get("GET /config").path("servers")))
			.as("Method marked as public has its own servers, public first")
			.satisfiesExactly(
					url -> then(url).endsWith("/api/v1/pub"),
					url -> then(url).endsWith("/api/v1/sec"))
			;
		then(ops.get("GET /config").has("x-sn-access"))
			.as("Access extension removed")
			.isFalse()
			;
		then(ops.values().stream().map(op -> op.path("operationId").asString()).toList())
			.as("Operation IDs unique")
			.doesNotHaveDuplicates()
			;
		// @formatter:on
	}

	@Test
	public void apiDocs_responseMediaTypes() throws Exception {
		// WHEN
		JsonNode root = JsonMapper.builder().build().readTree(apiDocsJson());
		Map<String, JsonNode> ops = operations(root);

		// THEN
		// @formatter:off
		then(ops)
			.as("Operations documented")
			.isNotEmpty()
			.allSatisfy((op, node) -> {
				for ( Entry<String, JsonNode> r : node.path("responses").properties() ) {
					then(r.getValue().path("content").propertyNames())
						.as("%s %s response declares specific media types", op, r.getKey())
						.doesNotContain("*/*")
						;
				}
			})
			;
		then(ops.get("GET /datum/list").path("responses").path("200").path("content")
				.propertyNames())
			.as("Result response offers every supported media type, JSON first, and CSV last")
			.startsWith(SpringdocConfig.RESPONSE_MEDIA_TYPES.toArray(String[]::new))
			.endsWith("text/csv")
			.hasSize(SpringdocConfig.RESPONSE_MEDIA_TYPES.size() + 1)
			;
		then(ops.entrySet().stream()
				.filter(e -> e.getValue().path("responses").path("200").path("content")
						.has("text/csv"))
				.map(Entry::getKey).toList())
			.as("CSV offered only by the operations that give readable CSV")
			.containsExactlyInAnyOrder(
					"GET /datum/list",
					"GET /datum/mostRecent",
					"GET /datum/reading",
					"GET /datum/stream/datum",
					"GET /datum/stream/reading",
					"GET /datum/stream/meta/node/ids",
					"GET /datum/stream/meta/loc/ids",
					"GET /nodes/sources",
					"GET /location",
					"GET /location/datum/list",
					"GET /location/datum/mostRecent",
					"GET /range/interval",
					"GET /location/datum/interval")
			;
		then(ops.values())
			.as("Response media types extension removed")
			.noneMatch(op -> op.has(SwaggerUtils.RESPONSE_MEDIA_TYPES_EXTENSION))
			;
		then(ops.get("GET /location/datum/sources").path("parameters").valueStream()
				.filter(p -> "locationId".equals(p.path("name").asString()))
				.map(p -> p.path("required").asBoolean()).toList())
			.as("Location sources documents one required location ID parameter")
			.containsExactly(true)
			;
		then(ops.get("GET /datum/stream/datum").path("responses").path("200")
				.path("content").propertyNames())
			.as("Stream response offers the media types the stream processors support")
			.containsExactly("application/json", "application/cbor", "text/csv")
			;
		then(ops.get("GET /datum/stream/datum").path("responses").path("422")
				.path("content").propertyNames())
			.as("Error response offers every supported media type")
			.containsExactlyElementsOf(SpringdocConfig.RESPONSE_MEDIA_TYPES)
			;
		// @formatter:on
	}

}
