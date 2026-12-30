/* ==================================================================
 * WebServiceControllerSupportTests.java - 24/12/2026 7:45:12 pm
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

import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import static org.assertj.core.api.BDDAssertions.then;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.context.support.StaticMessageSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import net.solarnetwork.central.web.GlobalExceptionRestController;
import net.solarnetwork.central.web.support.WebServiceControllerSupport;
import net.solarnetwork.central.web.support.WebServiceGlobalControllerSupport;
import net.solarnetwork.codec.jackson.JsonUtils;
import net.solarnetwork.domain.Location;
import net.solarnetwork.domain.Result;
import net.solarnetwork.domain.datum.Aggregation;
import tools.jackson.databind.JsonNode;

/**
 * Test cases for the {@link WebServiceControllerSupport} class.
 *
 * @author matt
 * @version 1.0
 */
public class WebServiceControllerSupportTests {

	/** A request body with properties of different types. */
	public static class TestInput {

		public @Nullable Long id;
		public int count;
		public @Nullable Instant date;
		public @Nullable Aggregation aggregation;
		public @Nullable List<Long> ids;
		public @Nullable Map<String, Long> sizes;
		public @Nullable TestInput child;

		/** A type with a hand-written deserializer. */
		public @Nullable Location location;

	}

	/** A request body that is created with its properties. */
	public static class TestEntity {

		public final Long id;
		public final String name;
		public final boolean enabled;

		@JsonCreator
		public TestEntity(@JsonProperty(value = "id", required = true) Long id,
				@JsonProperty("name") String name, @JsonProperty("enabled") boolean enabled) {
			super();
			this.id = id;
			this.name = requireNonNullArgument(name, "name");
			this.enabled = enabled;
		}

	}

	/**
	 * A controller with typed arguments, for the tests.
	 */
	@GlobalExceptionRestController
	public static class TestController {

		@GetMapping("/long/{id}")
		public Result<Object> longPathVariable(@PathVariable("id") Long id) {
			return Result.success(id);
		}

		@GetMapping("/uuid/{id}")
		public Result<Object> uuidPathVariable(@PathVariable("id") UUID id) {
			return Result.success(id);
		}

		@GetMapping("/int")
		public Result<Object> intParam(@RequestParam("count") int count) {
			return Result.success(count);
		}

		@GetMapping("/longs")
		public Result<Object> longsParam(@RequestParam("ids") Set<Long> ids) {
			return Result.success(ids);
		}

		@GetMapping("/date")
		public Result<Object> dateParam(@RequestParam("date") Instant date) {
			return Result.success(date);
		}

		@GetMapping("/enum")
		public Result<Object> enumParam(@RequestParam("aggregation") Aggregation aggregation) {
			return Result.success(aggregation);
		}

		@GetMapping("/header")
		public Result<Object> header(@RequestHeader("X-Count") Long count) {
			return Result.success(count);
		}

		@PostMapping("/input")
		public Result<Void> input(@RequestBody TestInput input) {
			return Result.success();
		}

		@PostMapping("/inputs")
		public Result<Void> inputs(@RequestBody List<TestInput> inputs) {
			return Result.success();
		}

		@PostMapping("/entity")
		public Result<Void> entity(@RequestBody TestEntity entity) {
			return Result.success();
		}

		@GetMapping("/too-large")
		public Result<Void> tooLarge(@RequestParam("max") long max) {
			throw new MaxUploadSizeExceededException(max);
		}

		@GetMapping("/multipart")
		public Result<Void> multipart() {
			throw new MultipartException("Oops.");
		}

		@PostMapping("/location")
		public Result<Void> location(@RequestBody Location location) {
			return Result.success();
		}

	}

	private WebServiceControllerSupport support;
	private MockMvc mvc;

	@BeforeEach
	public void setup() {
		support = new WebServiceControllerSupport();
		mvc = MockMvcBuilders.standaloneSetup(new TestController())
				.setControllerAdvice(support, new WebServiceGlobalControllerSupport())
				.setMessageConverters(new JacksonJsonHttpMessageConverter(JsonUtils.JSON_OBJECT_MAPPER))
				.build();
	}

	/**
	 * Perform a request that is not valid.
	 *
	 * @param request
	 *        the request
	 * @return the error message
	 */
	private String performInvalid(MockHttpServletRequestBuilder request) throws Exception {
		final MockHttpServletResponse response = mvc.perform(request.accept(MediaType.APPLICATION_JSON))
				.andReturn().getResponse();
		final JsonNode body = JsonUtils.JSON_OBJECT_MAPPER.readTree(response.getContentAsString());
		// @formatter:off
		then(response.getStatus())
			.as("Unprocessable status")
			.isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT.value())
			;
		then(body.path("success").asBoolean(true))
			.as("Error response body")
			.isFalse()
			;
		// @formatter:on
		return body.path("message").asString("");
	}

	private String performInvalidJson(String path, String json) throws Exception {
		return performInvalid(post(path).contentType(MediaType.APPLICATION_JSON).content(json));
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			/long/x                    | id
			/long/99999999999999999999 | id
			/uuid/x                    | id
			/int?count=x               | count
			/int?count=                | count
			/longs?ids=1,x             | ids
			/longs?ids=1&ids=x         | ids
			/date?date=x               | date
			/enum?aggregation=x        | aggregation
			""")
	public void wrongTypeParameter(String uri, String name) throws Exception {
		// WHEN
		String result = performInvalid(get(uri));

		// THEN
		// @formatter:off
		then(result)
			.as("Message is a sentence that names the path variable or parameter")
			.isEqualTo("The '%s' value is not valid.", name)
			;
		// @formatter:on
	}

	@Test
	public void wrongTypeHeader() throws Exception {
		// WHEN
		String result = performInvalid(get("/header").header("X-Count", "x"));

		// THEN
		// @formatter:off
		then(result)
			.as("Message is a sentence that names the header")
			.isEqualTo("The 'X-Count' value is not valid.")
			;
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', quoteCharacter = '`', textBlock = """
			/input    | {"id":"x"}                        | id
			/input    | {"id":{}}                         | id
			/input    | {"id":99999999999999999999}       | id
			/input    | {"count":"x"}                     | count
			/input    | {"date":"x"}                      | date
			/input    | {"aggregation":"x"}               | aggregation
			/input    | {"ids":"x"}                       | ids
			/input    | {"ids":[1,"x"]}                   | ids[1]
			/input    | {"sizes":{"a":1,"b":"x"}}         | sizes.b
			/input    | {"sizes":{"{0}'s":"x"}}           | sizes.{0}'s
			/input    | {"child":[]}                      | child
			/input    | {"child":{"child":{"id":"x"}}}    | child.child.id
			/input    | {"location":{"lat":"x"}}          | location.lat
			/inputs   | [{"id":1},{"id":"x"}]             | [1].id
			/inputs   | [1]                               | [0]
			/entity   | {"id":"x"}                        | id
			/location | {"name":"a","lat":"x"}            | lat
			""")
	public void wrongTypeJsonValue(String path, String json, String name) throws Exception {
		// WHEN
		String result = performInvalidJson(path, json);

		// THEN
		// @formatter:off
		then(result)
			.as("Message is a sentence that names the JSON property")
			.isEqualTo("The '%s' value is not valid.", name)
			;
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', quoteCharacter = '`', textBlock = """
			/input    | {"count":null}                    | count
			/entity   | {"name":"a","enabled":true}       | id
			/entity   | {"id":1,"name":"a"}               | enabled
			""")
	public void missingJsonValue(String path, String json, String name) throws Exception {
		// WHEN
		String result = performInvalidJson(path, json);

		// THEN
		// @formatter:off
		then(result)
			.as("Message is a sentence that names the missing JSON property")
			.isEqualTo("The '%s' property is required.", name)
			;
		// @formatter:on
	}

	@Test
	public void invalidEntityJson() throws Exception {
		// WHEN
		String result = performInvalidJson("/entity", """
				{"id":1, "enabled":true}
				""");

		// THEN
		// @formatter:off
		then(result)
			.as("Message is the reason the entity could not be created")
			.isEqualTo("The name argument must not be null.")
			;
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', quoteCharacter = '`', textBlock = """
			/input    | []
			/input    | "x"
			/input    | {} {}
			/inputs   | {"id":1}
			/location | []
			""")
	public void wrongTypeJsonBody(String path, String json) throws Exception {
		// WHEN
		String result = performInvalidJson(path, json);

		// THEN
		// @formatter:off
		then(result)
			.as("Message is a sentence about the whole body")
			.isEqualTo("The request body is not valid.")
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "", "null" })
	public void missingJsonBody(String json) throws Exception {
		// WHEN
		String result = performInvalidJson("/input", json);

		// THEN
		// @formatter:off
		then(result)
			.as("Message is a sentence, without the signature of the controller method")
			.isEqualTo("The request body is required.")
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { """
			{"id":x}""", """
			{"child":{"id":x}}""" })
	public void malformedJson(String json) throws Exception {
		// WHEN
		String result = performInvalidJson("/input", json);

		// THEN
		// @formatter:off
		then(result)
			.as("Message describes the syntax error")
			.startsWith("Malformed JSON: Unrecognized token 'x'")
			;
		// @formatter:on
	}

	@Test
	public void customMessages() throws Exception {
		// GIVEN
		final var messages = new StaticMessageSource();
		messages.addMessage("typeMismatch", Locale.FRENCH, "La valeur ''{0}'' est incorrecte.");
		support.setMessageSource(messages);

		// WHEN
		String paramResult = performInvalid(get("/long/x").locale(Locale.FRENCH));
		String jsonResult = performInvalid(
				post("/input").locale(Locale.FRENCH).contentType(MediaType.APPLICATION_JSON).content("""
						{"id":"x"}"""));
		String defaultResult = performInvalid(get("/long/x").locale(Locale.ENGLISH));

		// THEN
		// @formatter:off
		then(paramResult)
			.as("Parameter message resolved for request locale")
			.isEqualTo("La valeur 'id' est incorrecte.")
			;
		then(jsonResult)
			.as("JSON message resolved for request locale")
			.isEqualTo("La valeur 'id' est incorrecte.")
			;
		then(defaultResult)
			.as("Default message used when none defined for request locale")
			.isEqualTo("The 'id' value is not valid.")
			;
		// @formatter:on
	}

	private void thenError(String uri, String expectedCode, String expectedMessage) throws Exception {
		// WHEN
		final MockHttpServletResponse response = mvc.perform(get(uri).accept(MediaType.APPLICATION_JSON))
				.andReturn().getResponse();

		// THEN
		final JsonNode json = JsonUtils.JSON_OBJECT_MAPPER.readTree(response.getContentAsString());
		// @formatter:off
		then(response.getStatus())
			.as("Status code")
			.isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT.value())
			;
		then(json.path("code").stringValue(null))
			.as("Error code")
			.isEqualTo(expectedCode)
			;
		then(json.path("message").stringValue(null))
			.as("Error message")
			.isEqualTo(expectedMessage)
			;
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource({ "8196, 8.2 kB", "-1, 1.0 MB" })
	public void tooMuchData(long max, String expectedSize) throws Exception {
		final StaticMessageSource messageSource = new StaticMessageSource();
		messageSource.addMessage("error.web.upload-size-exceeded", Locale.ENGLISH, "At most {0}.");
		messageSource.setUseCodeAsDefaultMessage(false);
		support.setMessageSource(messageSource);

		thenError("/too-large?max=" + max, "WEB.00100", "At most %s.".formatted(expectedSize));
	}

	@Test
	public void multipartError() throws Exception {
		thenError("/multipart", "422", "Error parsing multipart HTTP request: Oops.");
	}

}
