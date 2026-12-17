/* ==================================================================
 * SpringdocConfig_OperationsTests.java - 16/12/2026 10:20:00 pm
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
import org.springframework.beans.BeanUtils;
import org.springframework.beans.BeanWrapperImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import net.solarnetwork.central.query.config.SpringdocConfig;
import net.solarnetwork.central.test.AbstractJUnit5CentralTransactionalTest;
import net.solarnetwork.central.web.domain.ApiDocs;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Test cases for the documentation of each SolarQuery API operation, as
 * configured by {@link SpringdocConfig}.
 *
 * @author matt
 * @version 1.0
 */
@SpringBootTest
@AutoConfigureMockMvc
public class SpringdocConfig_OperationsTests extends AbstractJUnit5CentralTransactionalTest {

	/** The OpenAPI path item properties that are operations. */
	private static final Set<String> HTTP_METHODS = Set.of("get", "put", "post", "delete", "options",
			"head", "patch", "trace");

	/** The API path prefixes, as the access server variable merges them. */
	private static final Pattern API_PATH = Pattern.compile("^/api/v1/(?:pub|sec)(/.*)$");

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

	@Test
	public void operations_described() {
		// THEN
		// @formatter:off
		then(ops)
			.as("Operations documented")
			.isNotEmpty()
			.allSatisfy((op, node) -> {
				then(isBlank(node.path("summary")))
					.as("%s has a summary", op)
					.isFalse()
					;
				then(isBlank(node.path("description")))
					.as("%s has a description", op)
					.isFalse()
					;
				then(node.path("externalDocs").path("url").asString(""))
					.as("%s links to its wiki documentation", op)
					.startsWith(ApiDocs.WIKI_URL)
					;
				for ( JsonNode p : node.path("parameters") ) {
					then(isBlank(p.path("description")))
						.as("%s parameter %s has a description", op, p.path("name").asString())
						.isFalse()
						;
				}
			})
			;
		then(root.path("tags").valueStream().toList())
			.as("Tags documented")
			.isNotEmpty()
			.allSatisfy(tag -> {
				then(isBlank(tag.path("description")))
					.as("Tag %s has a description", tag.path("name").asString())
					.isFalse()
					;
			})
			;
		then(isBlank(root.path("info").path("description")))
			.as("API has a description")
			.isFalse()
			;
		// @formatter:on
	}

	/**
	 * Get the example values of a media type.
	 */
	private static List<JsonNode> examples(JsonNode mediaType) {
		List<JsonNode> result = new ArrayList<>();
		if ( mediaType.has("example") ) {
			result.add(mediaType.path("example"));
		}
		for ( JsonNode ex : mediaType.path("examples") ) {
			result.add(ex.path("value"));
		}
		return result;
	}

	@Test
	public void operations_successExamples() {
		// THEN
		// @formatter:off
		then(ops)
			.as("Operations documented")
			.isNotEmpty()
			.allSatisfy((op, node) -> {
				JsonNode content = node.path("responses").path("200").path("content");
				then(content.propertyNames())
					.as("%s has a success response with content", op)
					.isNotEmpty()
					;
				then(examples(content.path(MediaType.APPLICATION_JSON_VALUE)))
					.as("%s success response has a JSON example", op)
					.isNotEmpty()
					.as("%s success response JSON examples are JSON, not text", op)
					.allSatisfy(ex -> then(ex.isContainer()).isTrue())
					;
				for ( Entry<String, JsonNode> mt : content.properties() ) {
					if ( !mt.getKey().contains("json") && !mt.getKey().equals("text/csv") ) {
						then(examples(mt.getValue()))
							.as("%s success response %s has no JSON example", op, mt.getKey())
							.isEmpty()
							;
					}
				}
			})
			;
		// @formatter:on
	}

	/**
	 * Map each "METHOD /path" of the API to its handler method, with paths
	 * relative to the access server URL.
	 */
	private Map<String, HandlerMethod> handlers() {
		Map<String, HandlerMethod> result = new LinkedHashMap<>();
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
					result.put(method.name() + " " + m.group(1), e.getValue());
				}
			}
		}
		return result;
	}

	/**
	 * Test if a query parameter binds to a handler method argument.
	 *
	 * <p>
	 * A parameter binds when the handler has a {@code @RequestParam} of that
	 * name, or a command object argument with a writable property of that path,
	 * as Spring's data binder would set it.
	 * </p>
	 */
	private static boolean binds(HandlerMethod handler, String name) {
		for ( MethodParameter p : handler.getMethodParameters() ) {
			RequestParam rp = p.getParameterAnnotation(RequestParam.class);
			if ( rp != null ) {
				String n = (!rp.name().isEmpty() ? rp.name() : p.getParameterName());
				if ( name.equals(n) ) {
					return true;
				}
				continue;
			}
			Class<?> type = p.getParameterType();
			if ( p.hasParameterAnnotation(PathVariable.class)
					|| p.hasParameterAnnotation(RequestHeader.class)
					|| p.hasParameterAnnotation(RequestBody.class) || BeanUtils.isSimpleProperty(type)
					|| ServletRequest.class.isAssignableFrom(type)
					|| ServletResponse.class.isAssignableFrom(type)
					|| WebRequest.class.isAssignableFrom(type) || Locale.class.equals(type)
					|| BindingResult.class.isAssignableFrom(type) || type.isInterface() ) {
				continue;
			}
			BeanWrapperImpl bean = new BeanWrapperImpl(BeanUtils.instantiateClass(type));
			bean.setAutoGrowNestedPaths(true);
			if ( bean.isWritableProperty(name) ) {
				return true;
			}
		}
		return false;
	}

	@Test
	public void operations_queryParametersBind() {
		// GIVEN
		Map<String, HandlerMethod> handlers = handlers();

		// THEN
		// @formatter:off
		then(ops)
			.as("Operations documented")
			.isNotEmpty()
			.allSatisfy((op, node) -> {
				HandlerMethod handler = handlers.get(op);
				then(handler)
					.as("%s has a handler", op)
					.isNotNull()
					;
				for ( JsonNode p : node.path("parameters") ) {
					if ( !"query".equals(p.path("in").asString()) ) {
						continue;
					}
					String name = p.path("name").asString();
					then(binds(handler, name))
						.as("%s query parameter %s binds to %s", op, name, handler.getShortLogMessage())
						.isTrue()
						;
				}
			})
			;
		// @formatter:on
	}

	private List<String> parameterNames(String op) {
		List<String> result = new ArrayList<>();
		for ( JsonNode p : ops.get(op).path("parameters") ) {
			result.add(p.path("name").asString());
		}
		return result;
	}

	private JsonNode parameter(String op, String name) {
		for ( JsonNode p : ops.get(op).path("parameters") ) {
			if ( name.equals(p.path("name").asString()) ) {
				return p;
			}
		}
		throw new AssertionError("Parameter %s not found in %s".formatted(name, op));
	}

	private static List<String> strings(JsonNode array) {
		return array.valueStream().map(JsonNode::asString).toList();
	}

	@Test
	public void stream_parameters() {
		// THEN
		// @formatter:off
		then(parameterNames("GET /datum/stream/datum"))
			.as("Stream datum parameters documented in order, without aliases or unused properties")
			.containsExactly("nodeId", "nodeIds", "sourceId", "sourceIds", "streamId", "streamIds",
					"startDate", "endDate", "localStartDate", "localEndDate", "mostRecent",
					"aggregation", "partialAggregation", "propertyName", "propertyNames",
					"includeStreamAliases", "combiningType", "nodeIdMaps", "sourceIdMaps", "max",
					"offset", "sorts[0].sortKey", "sorts[0].descending", "sorts[1].sortKey",
					"sorts[1].descending")
			;
		then(parameterNames("GET /datum/stream/reading"))
			.as("Stream reading parameters documented, with the reading type and tolerance last")
			.containsExactly("nodeId", "nodeIds", "sourceId", "sourceIds", "streamId", "streamIds",
					"startDate", "endDate", "localStartDate", "localEndDate", "aggregation",
					"partialAggregation", "rollupType", "rollupTypes", "propertyName",
					"propertyNames", "includeStreamAliases", "max", "offset", "sorts[0].sortKey",
					"sorts[0].descending", "sorts[1].sortKey", "sorts[1].descending",
					"readingType", "tolerance")
			;
		then(strings(parameter("GET /datum/stream/reading", "readingType").path("schema").path("enum")))
			.as("Reading types listed")
			.containsExactlyInAnyOrder("Difference", "DifferenceWithin", "NearestDifference",
					"CalculatedAt", "CalculatedAtDifference")
			;
		then(strings(parameter("GET /datum/stream/reading", "aggregation").path("schema").path("enum")))
			.as("Reading aggregations limited to those supported")
			.containsExactly("Hour", "Day", "Month")
			;
		then(strings(parameter("GET /datum/stream/datum", "sorts[0].sortKey").path("schema")
				.path("enum")))
			.as("Stream sort keys listed")
			.containsExactly("created", "node", "source", "stream", "time")
			;
		then(parameterNames("GET /datum/stream/meta/node"))
			.as("Node stream metadata parameters documented, without ignored paging")
			.containsExactly("nodeId", "nodeIds", "sourceId", "sourceIds", "streamId", "streamIds",
					"startDate", "endDate", "localStartDate", "localEndDate", "propertyNames",
					"instantaneousPropertyNames", "accumulatingPropertyNames",
					"statusPropertyNames", "includeStreamAliases")
			;
		then(parameterNames("GET /datum/stream/meta/loc/ids"))
			.as("Location stream metadata parameters use location IDs")
			.containsExactly("locationId", "locationIds", "sourceId", "sourceIds", "streamId",
					"streamIds", "startDate", "endDate", "localStartDate", "localEndDate",
					"propertyNames", "instantaneousPropertyNames", "accumulatingPropertyNames",
					"statusPropertyNames")
			;
		// @formatter:on
	}

	@Test
	public void stream_responses() {
		// GIVEN
		JsonNode schemas = root.path("components").path("schemas");

		// THEN
		// @formatter:off
		then(ops.get("GET /datum/stream/datum").path("responses").path("200").path("content")
				.path("application/json").path("schema").path("$ref").asString())
			.as("Stream datum response documented")
			.isEqualTo("#/components/schemas/DatumStreamResult")
			;
		then(schemas.path("DatumStreamResult").path("properties").propertyNames())
			.as("Stream result properties documented in order")
			.containsExactly("success", "code", "message", "meta", "data")
			;
		then(schemas.path("DatumStreamMetadata").path("properties").propertyNames())
			.as("Stream metadata properties documented in order")
			.containsExactly("streamId", "zone", "kind", "objectId", "sourceId", "location", "i",
					"a", "s")
			;
		then(ops.get("GET /datum/stream/meta/node/ids").path("responses").path("200")
				.path("content").path("text/csv").path("examples").propertyNames())
			.as("Stream ID CSV response has a CSV example")
			.containsExactly("list")
			;
		// @formatter:on
	}

}
