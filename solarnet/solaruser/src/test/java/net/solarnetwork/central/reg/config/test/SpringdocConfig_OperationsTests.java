/* ==================================================================
 * SpringdocConfig_OperationsTests.java - 18/12/2026 8:00:00 am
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

package net.solarnetwork.central.reg.config.test;

import static org.assertj.core.api.BDDAssertions.then;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.util.ClassUtils;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import io.swagger.v3.oas.annotations.Hidden;
import io.swagger.v3.oas.annotations.Operation;
import net.solarnetwork.central.reg.config.SpringdocConfig;
import net.solarnetwork.central.test.AbstractJUnit5CentralTransactionalTest;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Test cases for the documentation of each SolarUser API operation, as
 * configured by {@link SpringdocConfig}.
 *
 * @author matt
 * @version 1.0
 */
@SpringBootTest
@AutoConfigureMockMvc
@OpenApiDocsProfiles
public class SpringdocConfig_OperationsTests extends AbstractJUnit5CentralTransactionalTest {

	/** The OpenAPI path item properties that are operations. */
	private static final Set<String> HTTP_METHODS = Set.of("get", "put", "post", "delete", "options",
			"head", "patch", "trace");

	/**
	 * The API path prefixes, as the access server variable merges them, with
	 * any trailing slash, as the document drops those copies.
	 */
	private static final Pattern API_PATH = Pattern.compile("^/api/v1/(?:pub|sec)(/.*?)/?$");

	private static final JsonMapper MAPPER = JsonMapper.builder().build();

	@Autowired
	private MockMvc mvc;

	@Autowired
	@Qualifier("requestMappingHandlerMapping")
	private RequestMappingHandlerMapping handlerMapping;

	private JsonNode root;
	private Map<String, JsonNode> ops;

	@BeforeEach
	public void setup() throws Exception {
		// @formatter:off
		String json = mvc.perform(get("/api-docs/generated")
				.accept(MediaType.APPLICATION_JSON))
			.andExpect(status().isOk())
			.andReturn()
			.getResponse()
			.getContentAsString()
			;
		// @formatter:on
		root = MAPPER.readTree(json);
		ops = new LinkedHashMap<>();
		for ( Entry<String, JsonNode> path : root.path("paths").properties() ) {
			for ( Entry<String, JsonNode> op : path.getValue().properties() ) {
				if ( HTTP_METHODS.contains(op.getKey()) ) {
					ops.put(op.getKey().toUpperCase(Locale.ROOT) + " " + path.getKey(), op.getValue());
				}
			}
		}
	}

	private static boolean isBlank(JsonNode node) {
		return node.asString("").isBlank();
	}

	/**
	 * Map each "METHOD /path" of the API to its handler methods, with paths
	 * relative to the access server URL.
	 *
	 * <p>
	 * A path and method can have more than one handler, chosen by request
	 * conditions such as parameters or the content type.
	 * </p>
	 */
	private Map<String, List<HandlerMethod>> handlers() {
		Map<String, List<HandlerMethod>> result = new LinkedHashMap<>();
		for ( Entry<RequestMappingInfo, HandlerMethod> e : handlerMapping.getHandlerMethods()
				.entrySet() ) {
			Set<RequestMethod> methods = e.getKey().getMethodsCondition().getMethods();
			for ( String pattern : e.getKey().getPatternValues() ) {
				Matcher m = API_PATH.matcher(pattern);
				if ( !m.matches() ) {
					continue;
				}
				for ( RequestMethod method : (methods.isEmpty() ? Set.of(RequestMethod.GET)
						: methods) ) {
					List<HandlerMethod> list = result.computeIfAbsent(method.name() + " " + m.group(1),
							_ -> new ArrayList<>(2));
					if ( !list.contains(e.getValue()) ) {
						list.add(e.getValue());
					}
				}
			}
		}
		return result;
	}

	private static Class<?> controllerClass(HandlerMethod handler) {
		return ClassUtils.getUserClass(handler.getBeanType());
	}

	/**
	 * Test if a handler method is hidden from the document on purpose.
	 */
	private static boolean isHidden(HandlerMethod handler) {
		if ( AnnotatedElementUtils.hasAnnotation(handler.getMethod(), Hidden.class)
				|| AnnotatedElementUtils.hasAnnotation(controllerClass(handler), Hidden.class) ) {
			return true;
		}
		Operation op = AnnotatedElementUtils.findMergedAnnotation(handler.getMethod(), Operation.class);
		return (op != null && op.hidden());
	}

	@Test
	public void info_described() {
		// THEN
		// @formatter:off
		then(root.path("info").path("title").asString(""))
			.as("API has a title")
			.isEqualTo("SolarUser Application")
			;
		then(isBlank(root.path("info").path("description")))
			.as("API has a description")
			.isFalse()
			;
		then(isBlank(root.path("info").path("version")))
			.as("API has a version")
			.isFalse()
			;
		// @formatter:on
	}

	@Test
	public void operations_apiPathsOnly() {
		// GIVEN
		Map<String, List<HandlerMethod>> handlers = handlers();

		// THEN
		// @formatter:off
		then(ops)
			.as("Every operation is an API operation, not one of the browser UI")
			.allSatisfy((op, _) -> {
				then(handlers)
					.as("%s has an API handler", op)
					.containsKey(op)
					;
			})
			;
		// @formatter:on
	}

	@Test
	public void operations_documentedControllersOnly() {
		// GIVEN
		Map<String, List<HandlerMethod>> handlers = handlers();

		// THEN
		// @formatter:off
		then(ops)
			.as("Only the documented controllers' operations are included")
			.allSatisfy((op, _) -> {
				then(handlers.getOrDefault(op, List.of()))
					.as("%s handled by a documented controller", op)
					.anySatisfy(h -> then(SpringdocConfig.DOCUMENTED_CONTROLLERS)
							.contains(controllerClass(h)))
					;
			})
			;
		// @formatter:on
	}

	@Test
	public void documentedControllers_allOperationsIncluded() {
		// GIVEN
		Map<String, List<HandlerMethod>> handlers = handlers();

		// THEN
		for ( Entry<String, List<HandlerMethod>> e : handlers.entrySet() ) {
			for ( HandlerMethod h : e.getValue() ) {
				if ( !SpringdocConfig.DOCUMENTED_CONTROLLERS.contains(controllerClass(h))
						|| isHidden(h) ) {
					continue;
				}
				// @formatter:off
				then(ops)
					.as("Documented controller method %s included as %s", h.getShortLogMessage(),
							e.getKey())
					.containsKey(e.getKey())
					;
				// @formatter:on
			}
		}
	}

}
