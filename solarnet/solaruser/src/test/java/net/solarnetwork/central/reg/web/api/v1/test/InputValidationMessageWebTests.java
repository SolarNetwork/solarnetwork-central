/* ==================================================================
 * InputValidationMessageWebTests.java - 24/12/2026 4:36:20 pm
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

package net.solarnetwork.central.reg.web.api.v1.test;

import static org.assertj.core.api.BDDAssertions.then;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.PATCH;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.MessageSource;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.core.MethodParameter;
import org.springframework.core.annotation.AnnotationUtils;
import org.springframework.core.env.Profiles;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.util.ClassUtils;
import org.springframework.util.ReflectionUtils;
import org.springframework.validation.DefaultMessageCodesResolver;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.method.annotation.ModelFactory;
import jakarta.validation.Validator;
import jakarta.validation.metadata.CascadableDescriptor;
import jakarta.validation.metadata.ConstraintDescriptor;
import jakarta.validation.metadata.ContainerDescriptor;
import jakarta.validation.metadata.ContainerElementTypeDescriptor;
import jakarta.validation.metadata.ElementDescriptor;
import jakarta.validation.metadata.MethodDescriptor;
import jakarta.validation.metadata.MethodType;
import jakarta.validation.metadata.ParameterDescriptor;
import jakarta.validation.metadata.PropertyDescriptor;
import net.solarnetwork.central.test.AbstractJUnit5CentralTransactionalTest;
import net.solarnetwork.central.test.security.WithMockSecurityUser;

/**
 * Verify the application messages turn the validation errors of web inputs into
 * sentences.
 *
 * @author matt
 * @version 1.1
 */
@SpringBootTest
@AutoConfigureMockMvc
public class InputValidationMessageWebTests extends AbstractJUnit5CentralTransactionalTest {

	private static final String CONTROLLER_PACKAGE = "net.solarnetwork.central.reg.web";

	@Autowired
	private MockMvc mvc;

	@Autowired
	private Validator validator;

	@Autowired
	private MessageSource messageSource;

	private static String chars(int count) {
		return "x".repeat(count);
	}

	/**
	 * Get an account request body that is valid, apart from the currency.
	 */
	private static String accountJson(String currency) {
		return """
				{"account":{"currency":"%s", "locale":"en-NZ"},
				"address":{"name":"Tester", "email":"a@example.com", "street":["1 A St"],
					"country":"NZ", "timeZoneId":"Pacific/Auckland"}}
				""".formatted(currency);
	}

	/**
	 * Perform an invalid request.
	 *
	 * @param method
	 *        the HTTP method
	 * @param uri
	 *        the path and parameters
	 * @param json
	 *        the JSON request body, if any
	 * @param messages
	 *        all the error messages to expect, in any order
	 */
	private void performInvalid(HttpMethod method, String uri, @Nullable String json,
			List<String> messages) throws Exception {
		final MockHttpServletRequestBuilder req = request(method, URI.create(uri))
				.accept(MediaType.APPLICATION_JSON);
		if ( json != null ) {
			req.contentType(MediaType.APPLICATION_JSON).content(json);
		} else if ( method == POST ) {
			req.contentType(MediaType.APPLICATION_FORM_URLENCODED);
		}
		// @formatter:off
		final ResultActions result = mvc.perform(req)
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.code", is("VAL.00004")))
			.andExpect(jsonPath("$.errors[*].message", containsInAnyOrder(messages.toArray())))
			;
		// @formatter:on
		for ( String message : messages ) {
			result.andExpect(jsonPath("$.message", containsString(message)));
		}
	}

	private static Stream<Arguments> invalidForms() {
		final String tokens = "/api/v1/sec/user/auth-tokens";
		final String nodes = "/api/v1/sec/nodes";
		final String stream = "/api/v1/sec/datum/stream/meta/node/" + UUID.randomUUID();
		final String instructions = "/api/v1/sec/instr";
		// @formatter:off
		return Stream.of(
				arguments(POST, tokens + "/info", List.of(
						"The token ID is required.")),
				arguments(POST, tokens + "/info?tokenId=" + chars(21) + "&name=" + chars(129)
						+ "&description=" + chars(513), List.of(
						"The token ID must be no more than 20 characters long.",
						"The token name must be no more than 128 characters long.",
						"The token description must be no more than 512 characters long.")),
				arguments(POST, tokens + "/status", List.of(
						"The token ID is required.",
						"The token status is required.")),
				arguments(POST, tokens + "/status?status=Active&tokenId=" + chars(21), List.of(
						"The token ID must be no more than 20 characters long.")),

				arguments(POST, "/api/v1/sec/user/account/link", List.of(
						"The account email is required.",
						"The account password is required.")),

				arguments(POST, nodes + "/create-cert", List.of(
						"The time zone is required.",
						"The country code is required.",
						"The certificate password is required.")),
				arguments(POST, nodes + "/create-cert?keystorePassword=secret&country=NZL&timeZone="
						+ chars(65), List.of(
						"The time zone must be no more than 64 characters long.",
						"The time zone is not a valid time zone ID, such as America/New_York or"
								+ " Pacific/Auckland.",
						"The country code must be 2 characters long.",
						"The country code is not a valid two-letter ISO 3166 country code, such as"
								+ " US or NZ.")),
				arguments(POST, nodes + "/archived", List.of(
						"At least one node ID is required.",
						"The archived status is required.")),
				arguments(POST, nodes + "/archived?archived=true&nodeIds=1,,2", List.of(
						"Node IDs must not be empty.")),
				arguments(POST, nodes + "/cert/1", List.of(
						"The certificate password is required.")),
				arguments(POST, nodes + "/cert/renew/1", List.of(
						"The certificate password is required.")),

				arguments(POST, stream + "?sourceId=", List.of(
						"The source ID must not be empty.")),
				arguments(POST, stream + "?sourceId=" + chars(65), List.of(
						"The source ID must be no more than 64 characters long.")),
				arguments(PATCH, stream + "?sourceId=", List.of(
						"The source ID must not be empty.")),
				arguments(PATCH, stream + "?sourceId=" + chars(65), List.of(
						"The source ID must be no more than 64 characters long.")),

				arguments(POST, instructions + "/add?nodeId=1", List.of(
						"The instruction topic is required.")),
				arguments(POST, instructions + "/add?nodeIds=1,2&topic=" + chars(129)
						+ "&parameters%5B0%5D.name=" + chars(257), List.of(
						"The instruction topic must be no more than 128 characters long.",
						"The instruction parameter name must be no more than 256 characters long.")),
				arguments(POST, instructions + "/add/" + chars(129) + "?nodeId=1", List.of(
						"The instruction topic must be no more than 128 characters long.")),
				arguments(POST, instructions + "/exec?nodeId=1&topic=", List.of(
						"The instruction topic is required.")),
				arguments(POST, instructions + "/exec?nodeIds=1,2", List.of(
						"The instruction topic is required.")),
				arguments(POST, instructions + "/exec/" + chars(129) + "?nodeIds=1", List.of(
						"The instruction topic must be no more than 128 characters long.")),
				arguments(POST, instructions + "/updateState?state=Declined", List.of(
						"At least one node ID, instruction ID, state to match, start date, or end date is required.")),
				arguments(POST, instructions + "/updateState?state=Declined&nodeIds=&instructionIds=&states=",
						List.of(
						"The node IDs must not be empty.",
						"The instruction IDs must not be empty.",
						"The states to match must not be empty.")),

				// values of the wrong type
				arguments(POST, tokens + "/status?tokenId=t&status=x", List.of(
						"The 'status' value is not valid.")),
				arguments(POST, nodes + "/archived?archived=x&nodeIds=1,x", List.of(
						"The 'archived' value is not valid.",
						"The 'nodeIds' value is not valid.")),
				arguments(PATCH, stream + "?nodeId=x", List.of(
						"The 'nodeId' value is not valid.")),
				arguments(POST, instructions + "/add?nodeId=1&topic=a&expirationDate=x", List.of(
						"The 'expirationDate' value is not valid.")),
				arguments(GET, "/api/v1/sec/datum/stream/alias?nodeId=x", List.of(
						"The 'nodeId' value is not valid."))
			);
		// @formatter:on
	}

	@ParameterizedTest(name = "[{index}] {0} {2}")
	@MethodSource("invalidForms")
	@WithMockSecurityUser
	public void form(HttpMethod method, String uri, List<String> messages) throws Exception {
		performInvalid(method, uri, null, messages);
	}

	private static Stream<Arguments> invalidJson() {
		final String user = "/api/v1/sec/user";
		final String instructions = "/api/v1/sec/instr";
		// @formatter:off
		return Stream.of(
				arguments(user + "/account", "{}", List.of(
						"The account details are required.",
						"The address details are required.")),
				arguments(user + "/account/register", """
						{"account":{}, "address":{}}
						""", List.of(
						"The currency is required.",
						"The language is required.",
						"The name is required.",
						"The email address is required.",
						"The street address is required.",
						"The country code is required.",
						"The time zone is required.")),
				arguments(user + "/account", """
						{"account":{"currency":"NZD", "locale":"en-NZ"},
						"address":{"name":"%1$s", "email":"a@example.com", "street":["1 A St"],
							"locality":"%1$s", "stateOrProvince":"%1$s", "region":"%1$s",
							"postalCode":"%2$s", "country":"NZ", "timeZoneId":"Pacific/Auckland"}}
						""".formatted(chars(129), chars(33)), List.of(
						"The name must be no more than 128 characters long.",
						"The city must be no more than 128 characters long.",
						"The state or province must be no more than 128 characters long.",
						"The region must be no more than 128 characters long.",
						"The postal code must be no more than 32 characters long.")),
				arguments(user + "/account", accountJson("JPY"), List.of(
						"The currency is not a supported currency code, such as NZD or USD.")),
				arguments(user + "/account/register", accountJson("XXX"), List.of(
						"The currency is not a supported currency code, such as NZD or USD.")),
				arguments(user + "/flux/agg/pub/settings", """
						{"nodeIds":[1,null], "sourceIds":["","%s"], "publish":true}
						""".formatted(chars(65)), List.of(
						"Node IDs must not be empty.",
						"Source IDs must not be empty.",
						"Source IDs must be no more than 64 characters long.")),
				arguments(user + "/expire/configs/data", """
						{"name":"", "serviceIdentifier":"%s"}
						""".formatted(chars(129)), List.of(
						"The Expiration Policy name must not be empty.",
						"The Expiration Policy service ID must be no more than 128 characters long.")),
				arguments(user + "/expire/configs/data", """
						{"name":"a", "serviceIdentifier":"a", "expireDays":0}
						""", List.of(
						"The Expiration Policy days to expire must be at least 1.")),
				arguments(user + "/expire/configs/data", """
						{"name":"a", "serviceIdentifier":"a", "expireDays":36501}
						""", List.of(
						"The Expiration Policy days to expire must be no more than 36,500.")),
				arguments(user + "/expire/datum-delete/ids", """
						[null, {"kind":"l", "objectId":1, "sourceId":"a"}]
						""", List.of(
						"Datum identifiers must not be empty.",
						"Only node datum can be deleted.",
						"The datum timestamp is required.")),
				arguments(instructions + "/add", "{}", List.of(
						"The node ID is required.",
						"The instruction topic is required.")),
				arguments(instructions + "/add", """
						{"nodeId":1, "topic":"%s", "params":{"%s":"1"}}
						""".formatted(chars(129), chars(257)), List.of(
						"The instruction topic must be no more than 128 characters long.",
						"The instruction parameter name must be no more than 256 characters long.")),
				arguments(instructions + "/add/a", "{}", List.of(
						"The node ID is required.")),
				arguments(instructions + "/exec", "{\"nodeId\":1, \"topic\":\"\"}", List.of(
						"The instruction topic is required.")),
				arguments(instructions + "/exec/" + chars(129), "{\"nodeId\":1}", List.of(
						"The instruction topic must be no more than 128 characters long."))
			);
		// @formatter:on
	}

	@ParameterizedTest(name = "[{index}] {0} {2}")
	@MethodSource("invalidJson")
	@WithMockSecurityUser
	public void json(String uri, String json, List<String> messages) throws Exception {
		performInvalid(POST, uri, json, messages);
	}

	@ParameterizedTest
	@CsvSource(textBlock = """
			POST,   /api/v1/sec/datum/meta/1
			PUT,    /api/v1/sec/datum/meta/1
			DELETE, /api/v1/sec/datum/meta/1
			POST,   /api/v1/sec/location/meta/1
			PUT,    /api/v1/sec/location/meta/1
			DELETE, /api/v1/sec/location/meta/1
			""")
	@WithMockSecurityUser
	public void sourceIdParameter(HttpMethod method, String path) throws Exception {
		performInvalid(method, path + "?sourceId=", "{}", List.of("The source ID must not be empty."));
		for ( String uri : List.of(path + "?sourceId=" + chars(65), path + '/' + chars(65)) ) {
			performInvalid(method, uri, "{}",
					List.of("The source ID must be no more than 64 characters long."));
		}
	}

	@Test
	@WithMockSecurityUser
	public void secret() throws Exception {
		// WHEN
		// @formatter:off
		mvc.perform(request(POST, URI.create(
						"/api/v1/sec/nodes/create-cert?keystorePassword=%20&country=NZL&timeZone=UTC"))
				.contentType(MediaType.APPLICATION_FORM_URLENCODED))
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.errors[?(@.location == 'country' && @.rejectedValue == 'NZL')]")
					.isNotEmpty())
			.andExpect(jsonPath("$.errors[?(@.location == 'keystorePassword')]").isNotEmpty())
			.andExpect(jsonPath("$.errors[?(@.location == 'keystorePassword')].rejectedValue").isEmpty())
			;
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			POST  | /user/auth-tokens/status?tokenId=t&status=x                | status
			POST  | /nodes/archived?archived=x&nodeIds=1,x                     | archived,nodeIds
			POST  | /nodes/archived?archived=x                                 | archived,nodeIds
			POST  | /instr/add?nodeId=1&topic=a&expirationDate=x               | expirationDate
			GET   | /datum/stream/alias?nodeId=x                               | nodeId
			""")
	@WithMockSecurityUser
	public void location(HttpMethod method, String path, String locations) throws Exception {
		// WHEN
		// @formatter:off
		mvc.perform(request(method, URI.create("/api/v1/sec" + path))
				.accept(MediaType.APPLICATION_JSON)
				.contentType(MediaType.APPLICATION_FORM_URLENCODED))
			// THEN
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.errors[*].location",
					containsInAnyOrder((Object[]) locations.split(","))))
			;
		// @formatter:on
	}

	private static Stream<Arguments> unreadable() {
		final String settings = "/api/v1/sec/user/flux/agg/pub/settings";
		final String instructions = "/api/v1/sec/instr";
		// @formatter:off
		return Stream.of(
				// path variables and request parameters of the wrong type
				arguments(GET, "/api/v1/sec/nodes/meta/x", null,
						"The 'nodeId' value is not valid."),
				arguments(POST, "/api/v1/sec/user/auth-tokens/generate/x", null,
						"The 'type' value is not valid."),
				arguments(GET, instructions + "/viewActive?nodeId=x", null,
						"The 'nodeId' value is not valid."),
				arguments(GET, instructions + "/viewActive?nodeIds=1,x", null,
						"The 'nodeIds' value is not valid."),

				// JSON values of the wrong type
				arguments(POST, settings, "{\"publish\":\"x\"}",
						"The 'publish' value is not valid."),
				arguments(POST, settings, "{\"nodeIds\":[1,\"x\"]}",
						"The 'nodeIds[1]' value is not valid."),
				arguments(POST, instructions + "/add", "{\"topic\":\"a\",\"nodeId\":\"x\"}",
						"The 'nodeId' value is not valid."),
				arguments(POST, "/api/v1/sec/location/meta/request", "{\"location\":{\"lat\":\"x\"}}",
						"The 'location.lat' value is not valid."),

				// JSON of the wrong type, or without any
				arguments(POST, settings, "[]",
						"The request body is not valid."),
				arguments(POST, settings, "",
						"The request body is required.")
			);
		// @formatter:on
	}

	@ParameterizedTest(name = "[{index}] {0} {1} {2}")
	@MethodSource
	@WithMockSecurityUser
	public void unreadable(HttpMethod method, String uri, @Nullable String json, String message)
			throws Exception {
		// @formatter:off
		mvc.perform(request(method, URI.create(uri))
				.accept(MediaType.APPLICATION_JSON)
				.contentType(MediaType.APPLICATION_JSON)
				.content(json != null ? json : ""))
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.success", is(false)))
			.andExpect(jsonPath("$.message", is(message)))
			;
		// @formatter:on
	}

	/**
	 * Resolve the message of every constraint on an element, and on the
	 * elements within it, in the same way as Spring does for a violation.
	 *
	 * @param objectName
	 *        the object name to use in the message codes
	 * @param path
	 *        the path of the element in the object, empty for the object itself
	 * @param element
	 *        the element
	 * @param messages
	 *        the map to add the messages to, by their most specific code
	 */
	private <E extends ElementDescriptor & CascadableDescriptor & ContainerDescriptor> void resolveMessages(
			String objectName, String path, E element, Map<String, String> messages) {
		resolveConstraintMessages(objectName, path, element, messages);
		resolveNestedMessages(objectName, path, element, messages);
	}

	/**
	 * Resolve the messages of the constraints of an element itself.
	 */
	private void resolveConstraintMessages(String objectName, String path, ElementDescriptor element,
			Map<String, String> messages) {
		for ( ConstraintDescriptor<?> constraint : element.getConstraintDescriptors() ) {
			final String[] codes = new DefaultMessageCodesResolver().resolveMessageCodes(
					constraint.getAnnotation().annotationType().getSimpleName(), objectName, path,
					element.getElementClass());
			final Map<String, Object> attributes = new TreeMap<>(constraint.getAttributes());
			attributes.keySet().removeAll(Set.of("message", "groups", "payload"));
			final List<Object> args = new ArrayList<>(attributes.values());
			args.addFirst(path);
			messages.put(codes[0], messageSource.getMessage(
					new DefaultMessageSourceResolvable(codes, args.toArray(), "none"), Locale.ENGLISH));
		}
	}

	/**
	 * Resolve the messages of the constraints within an element.
	 */
	private <E extends ElementDescriptor & CascadableDescriptor & ContainerDescriptor> void resolveNestedMessages(
			String objectName, String path, E element, Map<String, String> messages) {
		if ( element.isCascaded() ) {
			for ( PropertyDescriptor prop : validator.getConstraintsForClass(element.getElementClass())
					.getConstrainedProperties() ) {
				resolveMessages(objectName,
						path.isEmpty() ? prop.getPropertyName() : path + '.' + prop.getPropertyName(),
						prop, messages);
			}
		}
		for ( ContainerElementTypeDescriptor item : element.getConstrainedContainerElementTypes() ) {
			resolveMessages(objectName, path + "[0]", item, messages);
		}
	}

	/**
	 * Get the object name Spring uses for a controller method parameter.
	 */
	private static String objectName(Class<?> controller, MethodDescriptor method,
			ParameterDescriptor param) {
		final Class<?>[] types = method.getParameterDescriptors().stream()
				.map(ElementDescriptor::getElementClass).toArray(Class<?>[]::new);
		final MethodParameter p = new MethodParameter(
				ReflectionUtils.findMethod(controller, method.getName(), types), param.getIndex());
		final RequestPart part = p.getParameterAnnotation(RequestPart.class);
		// a part of a multipart request has the name of the part
		return (part != null ? AnnotationUtils.synthesizeAnnotation(part, p.getParameter()).name()
				: ModelFactory.getNameForParameter(p));
	}

	@Test
	public void everyConstraintHasMessage() {
		// GIVEN
		// look at the controllers of all profiles, not only those active here
		final var scanner = new ClassPathScanningCandidateComponentProvider(false,
				new StandardEnvironment() {

					@Override
					public boolean acceptsProfiles(Profiles profiles) {
						return true;
					}

				});
		scanner.addIncludeFilter(new AnnotationTypeFilter(Controller.class));
		final Map<String, String> messages = new TreeMap<>();

		// WHEN
		for ( BeanDefinition def : scanner.findCandidateComponents(CONTROLLER_PACKAGE) ) {
			final Class<?> controller = ClassUtils.resolveClassName(def.getBeanClassName(), null);
			for ( MethodDescriptor method : validator.getConstraintsForClass(controller)
					.getConstrainedMethods(MethodType.NON_GETTER) ) {
				for ( ParameterDescriptor param : method.getParameterDescriptors() ) {
					if ( param.isCascaded() ) {
						// a form, query, or request body object
						resolveMessages(objectName(controller, method, param), "", param, messages);
					} else if ( param.hasConstraints() ) {
						// a request parameter or path variable
						resolveMessages(
								ClassUtils.getShortNameAsProperty(controller) + '#' + method.getName(),
								param.getName(), param, messages);
					}
					for ( ContainerElementTypeDescriptor item : param
							.getConstrainedContainerElementTypes() ) {
						// a request body list: the messages of an item itself are those of
						// the parameter, the ones of its properties those of its class
						resolveConstraintMessages(
								ClassUtils.getShortNameAsProperty(controller) + '#' + method.getName(),
								param.getName(), item, messages);
						resolveNestedMessages(ClassUtils.getShortNameAsProperty(item.getElementClass()),
								"", item, messages);
					}
				}
			}
		}

		// THEN
		// @formatter:off
		then(messages.entrySet())
			.as("Constraints found")
			.isNotEmpty()
			.filteredOn(e -> !e.getValue().matches("[A-Z].*\\."))
			.as("No constraint without a sentence for a message")
			.isEmpty()
			;
		// @formatter:on
	}

}
