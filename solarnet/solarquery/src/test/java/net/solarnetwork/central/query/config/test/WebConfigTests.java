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
import java.util.LinkedHashMap;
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
			.as("Secure and public methods documented")
			.containsKeys("GET /api/v1/sec/nodes", "GET /api/v1/pub/datum/list")
			.allSatisfy((op, security) -> {
				if ( op.contains("/sec/") ) {
					then(security)
						.as("%s requires the token", op)
						.isEqualTo("[{\"%s\":[]}]".formatted(TOKEN_SECURITY_SCHEME_NAME))
						;
				} else {
					then(security)
						.as("%s has no security requirement", op)
						.isNull()
						;
				}
			})
			;
		// @formatter:on
	}

}
