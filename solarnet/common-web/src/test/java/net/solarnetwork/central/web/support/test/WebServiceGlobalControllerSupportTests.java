/* ==================================================================
 * WebServiceGlobalControllerSupportTests.java - 18/12/2026 1:12:40 pm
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

package net.solarnetwork.central.web.support.test;

import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenExceptionOfType;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import java.io.IOException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.webmvc.error.ErrorController;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import jakarta.servlet.http.HttpServletResponse;
import net.solarnetwork.central.web.IncompleteResponseException;
import net.solarnetwork.central.web.support.WebServiceGlobalControllerSupport;
import net.solarnetwork.domain.Result;
import net.solarnetwork.domain.datum.Aggregation;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Test cases for the {@link WebServiceGlobalControllerSupport} class.
 *
 * @author matt
 * @version 1.1
 */
public class WebServiceGlobalControllerSupportTests {

	private static final JsonMapper MAPPER = JsonMapper.builder().build();

	/**
	 * A controller with required and typed request parameters, for the tests.
	 */
	@RestController
	public static class TestController {

		/**
		 * Echo a required parameter.
		 *
		 * @param name
		 *        the name
		 * @return the name
		 */
		@GetMapping("/required-param")
		public Result<String> requiredParam(@RequestParam("name") String name) {
			return Result.success(name);
		}

		/**
		 * Echo a required form field.
		 *
		 * @param status
		 *        the status
		 * @return the status
		 */
		@PostMapping("/required-form-field")
		public Result<String> requiredFormField(@RequestParam("status") String status) {
			return Result.success(status);
		}

		/**
		 * Echo the name of a required multipart file.
		 *
		 * @param data
		 *        the file
		 * @return the file name
		 */
		@PostMapping("/required-part")
		public Result<String> requiredPart(@RequestPart("data") MultipartFile data) {
			return Result.success(data.getOriginalFilename());
		}

		/**
		 * Echo a typed path variable.
		 *
		 * @param id
		 *        the ID
		 * @return the ID
		 */
		@GetMapping("/typed-path/{id}")
		public Result<Long> typedPathVariable(@PathVariable("id") Long id) {
			return Result.success(id);
		}

		/**
		 * Echo a typed parameter.
		 *
		 * @param aggregation
		 *        the aggregation
		 * @return the aggregation
		 */
		@GetMapping("/typed-param")
		public Result<Aggregation> typedParam(@RequestParam("aggregation") Aggregation aggregation) {
			return Result.success(aggregation);
		}

		/**
		 * Fail to complete a response.
		 *
		 * @throws IOException
		 *         always
		 */
		@GetMapping("/incomplete")
		public void incomplete() throws IOException {
			throw new IncompleteResponseException("Test", new IllegalStateException("Test cause"));
		}

	}

	/**
	 * An error controller, like the servlet container uses for errors that are
	 * passed on to it.
	 */
	@RestController
	public static class TestErrorController implements ErrorController {

		/**
		 * Return an error, possibly after some results have been sent already.
		 *
		 * @param sent
		 *        the results sent already
		 * @param response
		 *        the response
		 * @return the error
		 * @throws IOException
		 *         if an IO error occurs
		 */
		@GetMapping("/error")
		public ResponseEntity<String> error(@RequestParam("sent") String sent,
				HttpServletResponse response) throws IOException {
			if ( !sent.isEmpty() ) {
				response.getOutputStream().print(sent);
				response.flushBuffer();
			}
			return ResponseEntity.internalServerError().body("Error!");
		}

	}

	private MockMvc mvc;

	@BeforeEach
	public void setup() {
		mvc = MockMvcBuilders.standaloneSetup(new TestController(), new TestErrorController())
				.setControllerAdvice(new WebServiceGlobalControllerSupport()).build();
	}

	private static JsonNode json(MockHttpServletResponse response) throws Exception {
		return MAPPER.readTree(response.getContentAsString());
	}

	@Test
	public void missingRequestParameter() throws Exception {
		// WHEN
		MockHttpServletResponse response = mvc
				.perform(get("/required-param").accept(MediaType.APPLICATION_JSON)).andReturn()
				.getResponse();

		// THEN
		JsonNode body = json(response);
		// @formatter:off
		then(response.getStatus())
			.as("Bad request status")
			.isEqualTo(HttpStatus.BAD_REQUEST.value())
			;
		then(body.path("success").asBoolean(true))
			.as("Error response body")
			.isFalse()
			;
		then(body.path("code").asString(""))
			.as("Missing parameter error code")
			.isEqualTo("VAL.00008")
			;
		then(body.path("message").asString(""))
			.as("Message names the missing parameter")
			.contains("[name]")
			;
		// @formatter:on
	}

	@Test
	public void missingFormField() throws Exception {
		// WHEN
		MockHttpServletResponse response = mvc
				.perform(post("/required-form-field").contentType(MediaType.APPLICATION_FORM_URLENCODED)
						.content("other=1").accept(MediaType.APPLICATION_JSON))
				.andReturn().getResponse();

		// THEN
		JsonNode body = json(response);
		// @formatter:off
		then(response.getStatus())
			.as("Bad request status")
			.isEqualTo(HttpStatus.BAD_REQUEST.value())
			;
		then(body.path("success").asBoolean(true))
			.as("Error response body")
			.isFalse()
			;
		then(body.path("message").asString(""))
			.as("Message names the missing form field")
			.contains("[status]")
			;
		// @formatter:on
	}

	@Test
	public void missingRequestPart() throws Exception {
		// GIVEN
		MockMultipartFile other = new MockMultipartFile("other", "other.txt", MediaType.TEXT_PLAIN_VALUE,
				"Hello".getBytes());

		// WHEN
		MockHttpServletResponse response = mvc
				.perform(multipart("/required-part").file(other).accept(MediaType.APPLICATION_JSON))
				.andReturn().getResponse();

		// THEN
		JsonNode body = json(response);
		// @formatter:off
		then(response.getStatus())
			.as("Bad request status")
			.isEqualTo(HttpStatus.BAD_REQUEST.value())
			;
		then(body.path("success").asBoolean(true))
			.as("Error response body")
			.isFalse()
			;
		then(body.path("code").asString(""))
			.as("Missing parameter error code")
			.isEqualTo("VAL.00008")
			;
		then(body.path("message").asString(""))
			.as("Message names the missing part")
			.contains("[data]")
			;
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource(textBlock = """
			/typed-path/x,              id
			/typed-param?aggregation=x, aggregation
			""")
	public void wrongTypeParameter(String uri, String name) throws Exception {
		// WHEN
		MockHttpServletResponse response = mvc.perform(get(uri).accept(MediaType.APPLICATION_JSON))
				.andReturn().getResponse();

		// THEN
		JsonNode body = json(response);
		// @formatter:off
		then(response.getStatus())
			.as("Unprocessable status")
			.isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT.value())
			;
		then(body.path("success").asBoolean(true))
			.as("Error response body")
			.isFalse()
			;
		then(body.path("message").asString(""))
			.as("Message is a sentence that names the path variable or parameter")
			.isEqualTo("The '%s' value is not valid.", name)
			;
		// @formatter:on
	}

	@Test
	public void parameterGiven() throws Exception {
		// WHEN
		MockHttpServletResponse response = mvc
				.perform(get("/required-param").param("name", "foo").accept(MediaType.APPLICATION_JSON))
				.andReturn().getResponse();

		// THEN
		JsonNode body = json(response);
		// @formatter:off
		then(response.getStatus())
			.as("OK status")
			.isEqualTo(HttpStatus.OK.value())
			;
		then(body.path("data").asString(""))
			.as("Handler ran")
			.isEqualTo("foo")
			;
		// @formatter:on
	}

	@Test
	public void incompleteResponse_passedOn() {
		// @formatter:off
		thenExceptionOfType(IncompleteResponseException.class)
			.as("Exception passed on to the servlet container")
			.isThrownBy(() -> {
				mvc.perform(get("/incomplete"));
			})
			;
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource(textBlock = """
			'',        Error!
			[1.2.3,    [1.2.3
			""")
	public void errorController_notMixedWithResults(String sent, String expected) throws Exception {
		// WHEN
		MockHttpServletResponse response = mvc.perform(get("/error").param("sent", sent)).andReturn()
				.getResponse();

		// THEN
		// @formatter:off
		then(response.getContentAsString())
			.as("Error only written if no results have been sent")
			.isEqualTo(expected)
			;
		// @formatter:on
	}

}
