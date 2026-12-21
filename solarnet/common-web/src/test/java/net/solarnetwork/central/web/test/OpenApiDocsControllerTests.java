/* ==================================================================
 * OpenApiDocsControllerTests.java - 17/12/2026 2:30:00 pm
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

package net.solarnetwork.central.web.test;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.head;
import java.security.MessageDigest;
import java.util.HexFormat;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.stereotype.Controller;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.RequestMapping;
import net.solarnetwork.central.web.OpenApiDocsController;

/**
 * Test cases for the {@link OpenApiDocsController} class.
 *
 * @author matt
 * @version 1.0
 */
public class OpenApiDocsControllerTests {

	private static final String DOCUMENT = "{\"openapi\":\"3.1.0\",\"info\":{\"title\":\"Test\"}}";

	@Controller
	@RequestMapping(OpenApiDocsController.DEFAULT_PATH)
	static class TestOpenApiDocsController extends OpenApiDocsController {

		TestOpenApiDocsController(Resource document) {
			super(document);
		}

	}

	private TestOpenApiDocsController controller;
	private MockMvc mvc;

	@BeforeEach
	public void setup() {
		controller = new TestOpenApiDocsController(new ByteArrayResource(DOCUMENT.getBytes(UTF_8)));
		mvc = MockMvcBuilders.standaloneSetup(controller).build();
	}

	private static String sha256Hex(String s) throws Exception {
		return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(s.getBytes(UTF_8)));
	}

	@Test
	public void etag() throws Exception {
		// THEN
		// @formatter:off
		then(controller.getEtag())
			.as("Entity tag is the SHA-256 of the document")
			.isEqualTo(sha256Hex(DOCUMENT))
			;
		// @formatter:on
	}

	@Test
	public void get_document() throws Exception {
		// WHEN
		MockHttpServletResponse res = mvc.perform(get(OpenApiDocsController.DEFAULT_PATH)).andReturn()
				.getResponse();

		// THEN
		// @formatter:off
		then(res)
			.as("OK")
			.returns(200, from(MockHttpServletResponse::getStatus))
			.as("JSON")
			.returns("application/json", from(MockHttpServletResponse::getContentType))
			.as("Weak entity tag from the document hash, so the response can be compressed")
			.returns("W/\"" + sha256Hex(DOCUMENT) + '"', from(r -> r.getHeader(HttpHeaders.ETAG)))
			.as("Clients revalidate a cached copy")
			.returns("no-cache", from(r -> r.getHeader(HttpHeaders.CACHE_CONTROL)))
			;
		then(res.getContentAsString(UTF_8))
			.as("The document")
			.isEqualTo(DOCUMENT)
			;
		// @formatter:on
	}

	@Test
	public void get_notModified() throws Exception {
		// WHEN
		MockHttpServletResponse res = mvc.perform(get(OpenApiDocsController.DEFAULT_PATH)
				.header(HttpHeaders.IF_NONE_MATCH, '"' + controller.getEtag() + '"')).andReturn()
				.getResponse();

		// THEN
		// @formatter:off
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
	public void get_notModified_weak() throws Exception {
		// WHEN
		MockHttpServletResponse res = mvc.perform(get(OpenApiDocsController.DEFAULT_PATH)
				.header(HttpHeaders.IF_NONE_MATCH, "W/\"" + controller.getEtag() + '"')).andReturn()
				.getResponse();

		// THEN
		// @formatter:off
		then(res)
			.as("Not modified, for the weak entity tag the server sends")
			.returns(304, from(MockHttpServletResponse::getStatus))
			;
		// @formatter:on
	}

	@Test
	public void get_otherEtag() throws Exception {
		// WHEN
		MockHttpServletResponse res = mvc.perform(get(OpenApiDocsController.DEFAULT_PATH)
				.header(HttpHeaders.IF_NONE_MATCH, "\"something-else\"")).andReturn().getResponse();

		// THEN
		// @formatter:off
		then(res)
			.as("A stale copy gets the document")
			.returns(200, from(MockHttpServletResponse::getStatus))
			;
		then(res.getContentAsString(UTF_8))
			.as("The document")
			.isEqualTo(DOCUMENT)
			;
		// @formatter:on
	}

	@Test
	public void head_document() throws Exception {
		// WHEN
		MockHttpServletResponse res = mvc.perform(head(OpenApiDocsController.DEFAULT_PATH)).andReturn()
				.getResponse();

		// THEN
		// @formatter:off
		then(res)
			.as("OK")
			.returns(200, from(MockHttpServletResponse::getStatus))
			.as("Entity tag")
			.returns("W/\"" + sha256Hex(DOCUMENT) + '"', from(r -> r.getHeader(HttpHeaders.ETAG)))
			;
		// @formatter:on
	}

	@Test
	public void get_missingDocument() throws Exception {
		// GIVEN
		var missing = new TestOpenApiDocsController(new ClassPathResource("not-there.json"));
		MockMvc missingMvc = MockMvcBuilders.standaloneSetup(missing).build();

		// WHEN
		MockHttpServletResponse res = missingMvc.perform(get(OpenApiDocsController.DEFAULT_PATH))
				.andReturn().getResponse();

		// THEN
		// @formatter:off
		then(missing.getEtag())
			.as("No entity tag for a missing document")
			.isNull()
			;
		then(res)
			.as("A missing document is not found")
			.returns(404, from(MockHttpServletResponse::getStatus))
			;
		// @formatter:on
	}

	@Test
	public void construct_unreadableDocument() {
		// GIVEN
		Resource unreadable = new ByteArrayResource(new byte[0]) {

			@Override
			public java.io.InputStream getInputStream() throws java.io.IOException {
				throw new java.io.IOException("Nope");
			}

		};

		// WHEN
		// @formatter:off
		thenThrownBy(() -> new OpenApiDocsController(unreadable))
			.as("A document that exists but cannot be read fails when the controller is created")
			.isInstanceOf(IllegalArgumentException.class)
			.hasMessageContaining("cannot be read")
			;
		// @formatter:on
	}

	@Test
	public void construct_nullDocument() {
		// WHEN
		// @formatter:off
		thenThrownBy(() -> new OpenApiDocsController(null))
			.as("A document is required")
			.isInstanceOf(IllegalArgumentException.class)
			;
		// @formatter:on
	}

}
