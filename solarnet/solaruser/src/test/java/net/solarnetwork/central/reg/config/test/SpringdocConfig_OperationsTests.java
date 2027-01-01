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

import static java.util.stream.Collectors.toMap;
import static java.util.stream.Collectors.toSet;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenObject;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import java.beans.PropertyDescriptor;
import java.io.IOException;
import java.lang.reflect.Method;
import java.security.Principal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.apache.commons.lang3.Strings;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.BeanWrapperImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.core.MethodParameter;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.core.type.AnnotationMetadata;
import org.springframework.core.type.classreading.CachingMetadataReaderFactory;
import org.springframework.core.type.classreading.MetadataReaderFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.util.ClassUtils;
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
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.Hidden;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import net.solarnetwork.central.reg.config.SpringdocConfig;
import net.solarnetwork.central.reg.config.WebSecurityConfig;
import net.solarnetwork.central.reg.web.api.v1.NodeEventController;
import net.solarnetwork.central.test.AbstractJUnit5CentralTransactionalTest;
import net.solarnetwork.central.web.domain.ApiDocs;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.exc.UnrecognizedPropertyException;
import tools.jackson.databind.json.JsonMapper;

/**
 * Test cases for the documentation of each SolarUser API operation, as
 * configured by {@link SpringdocConfig}.
 *
 * @author matt
 * @version 1.1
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

	/**
	 * The documented paths of the handlers outside the API paths, by their
	 * mapping pattern.
	 */
	private static final Map<String, String> NON_API_PATHS = Map.of("/associate.*",
			"/associate.{format}");

	/**
	 * The operations that are left out of the document on purpose: all of their
	 * handlers are hidden.
	 */
	// @formatter:off
	private static final List<String> UNDOCUMENTED_OPERATIONS = List.of(
			// for administrators only
			"POST /location/meta/{locationId}",
			"PUT /location/meta/{locationId}",
			"DELETE /location/meta/{locationId}",
			"POST /location/meta/{locationId}/{sourceId}",
			"PUT /location/meta/{locationId}/{sourceId}",
			"DELETE /location/meta/{locationId}/{sourceId}",
			"GET /user/meta/{userId}",
			"POST /user/meta/{userId}",
			"PUT /user/meta/{userId}",
			"DELETE /user/meta/{userId}",
			"GET /users/meta/{userId}",
			"POST /users/meta/{userId}",
			"PUT /users/meta/{userId}",
			"DELETE /users/meta/{userId}",
			// a second form of DELETE /user/dnp3/trusted-issuer-certs
			"DELETE /user/dnp3/trusted-issuer-certs/{identifier}",
			// the node event hooks, which are deprecated
			"GET /user/event/node/topics",
			"GET /user/event/node/hook/services",
			"GET /user/event/node/hooks",
			"POST /user/event/node/hooks",
			"GET /user/event/node/hooks/{id}",
			"DELETE /user/event/node/hooks/{id}");
	// @formatter:on

	/** The authorities needed by paths, other than that of all users. */
	// @formatter:off
	private static final Map<String, String> PATH_AUTHORITIES = Map.of(
			"/user/billing", WebSecurityConfig.BILLING_AUTHORITY,
			"/user/c2c", WebSecurityConfig.CLOUD_INTEGRATIONS_AUTHORITY,
			"/user/din", WebSecurityConfig.DATUM_INPUT_AUTHORITY,
			"/user/dnp3", WebSecurityConfig.DNP3_AUTHORITY,
			"/user/export", WebSecurityConfig.EXPORT_AUTHORITY,
			"/user/import", WebSecurityConfig.IMPORT_AUTHORITY,
			"/user/inin", WebSecurityConfig.INSTRUCTION_INPUT_AUTHORITY,
			"/user/ocpp", WebSecurityConfig.OCPP_AUTHORITY,
			"/user/oscp", WebSecurityConfig.OSCP_AUTHORITY);
	// @formatter:on

	private static final JsonMapper MAPPER = JsonMapper.builder().build();

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JsonMapper jsonMapper;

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
	 * relative to the access server URL, and the {@link #NON_API_PATHS} and
	 * {@link SpringdocConfig#ALIAS_PATHS} as documented.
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
				pattern = SpringdocConfig.ALIAS_PATHS.getOrDefault(Strings.CS.removeEnd(pattern, "/"),
						pattern);
				Matcher m = API_PATH.matcher(pattern);
				final String path;
				if ( m.matches() ) {
					path = m.group(1);
				} else if ( NON_API_PATHS.containsKey(pattern) ) {
					path = NON_API_PATHS.get(pattern);
				} else {
					continue;
				}
				for ( RequestMethod method : (methods.isEmpty() ? Set.of(RequestMethod.GET)
						: methods) ) {
					List<HandlerMethod> list = result.computeIfAbsent(method.name() + " " + path,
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
	public void handlers_documented() {
		// GIVEN
		Map<String, List<HandlerMethod>> handlers = handlers();

		// WHEN
		List<String> undocumented = handlers.keySet().stream().filter(op -> !ops.containsKey(op))
				.sorted().toList();

		// THEN
		// @formatter:off
		then(undocumented)
			.as("Every API operation is documented, unless it is left out on purpose")
			.containsExactlyInAnyOrderElementsOf(UNDOCUMENTED_OPERATIONS)
			.as("An operation that is left out is hidden in the code")
			.allSatisfy(op -> then(handlers.get(op)).allMatch(h -> isHidden(h)))
			;
		// @formatter:on
	}

	/**
	 * A controller that is not active, such as one of a profile that
	 * {@link OpenApiDocsProfiles} does not have, would be missing from the
	 * document without any other test failing.
	 */
	@Test
	public void controllers_active() throws IOException {
		// GIVEN
		Set<String> active = handlerMapping.getHandlerMethods().values().stream()
				.map(h -> controllerClass(h).getName()).collect(toSet());

		// WHEN
		List<String> controllers = new ArrayList<>();
		MetadataReaderFactory readers = new CachingMetadataReaderFactory();
		for ( Resource r : new PathMatchingResourcePatternResolver()
				.getResources("classpath*:net/solarnetwork/central/reg/**/*.class") ) {
			AnnotationMetadata meta = readers.getMetadataReader(r).getAnnotationMetadata();
			if ( meta.isConcrete() && meta.isAnnotated(Controller.class.getName()) ) {
				controllers.add(meta.getClassName());
			}
		}

		// THEN
		// @formatter:off
		then(controllers)
			.as("Controllers found")
			.contains(NodeEventController.class.getName())
			.as("Every controller is active, so its methods are checked")
			.isSubsetOf(active)
			;
		// @formatter:on
	}

	/**
	 * Get the name that a getter method's property has in the document.
	 */
	private static String apiPropertyName(Method getter) {
		JsonProperty json = AnnotatedElementUtils.findMergedAnnotation(getter, JsonProperty.class);
		if ( json != null && !json.value().isEmpty() ) {
			return json.value();
		}
		Schema schema = AnnotatedElementUtils.findMergedAnnotation(getter, Schema.class);
		if ( schema != null && !schema.name().isEmpty() ) {
			return schema.name();
		}
		PropertyDescriptor prop = BeanUtils.findPropertyForMethod(getter);
		return (prop != null ? prop.getName() : null);
	}

	/**
	 * Java does not return the methods of an interface in a fixed order, so the
	 * query parameters of a type that does not list all of its properties can
	 * change places in the document.
	 */
	@Test
	public void queryParameterTypes_ordered() throws Exception {
		// GIVEN
		List<Class<?>> types = new ArrayList<>();
		for ( Resource r : new PathMatchingResourcePatternResolver().getResources(
				"classpath*:net/solarnetwork/central/**/web/domain/**/*Parameters.class") ) {
			Class<?> type = ClassUtils.forName(new CachingMetadataReaderFactory().getMetadataReader(r)
					.getClassMetadata().getClassName(), getClass().getClassLoader());
			if ( type.isAnnotationPresent(JsonPropertyOrder.class) ) {
				types.add(type);
			}
		}

		// THEN
		// @formatter:off
		then(types)
			.as("Types of query parameters found")
			.isNotEmpty()
			.allSatisfy(type -> {
				then(type.getAnnotation(JsonPropertyOrder.class).value())
					.as("%s has the order of all its properties", type.getSimpleName())
					.contains(Stream.of(type.getMethods())
							.map(m -> apiPropertyName(m))
							.filter(Objects::nonNull)
							.toArray(String[]::new))
					;
			})
			;
		// @formatter:on
	}

	@Test
	public void tags_grouped() {
		// GIVEN
		List<String> tags = root.path("tags").valueStream().map(t -> t.path("name").asString()).toList();

		// WHEN
		List<JsonNode> groups = root.path("x-tagGroups").valueStream().toList();

		// THEN
		// @formatter:off
		then(groups)
			.as("Tags are in groups, which have a name")
			.isNotEmpty()
			.allSatisfy(g -> then(isBlank(g.path("name"))).isFalse())
			;
		then(groups.stream().flatMap(g -> g.path("tags").valueStream()).map(JsonNode::asString).toList())
			.as("Every tag is in one group, as tools do not show a tag without one")
			.containsExactlyInAnyOrderElementsOf(tags)
			;
		// @formatter:on
	}

	/**
	 * The authority that the operations of a path need, as
	 * {@code WebSecurityConfig} requires it, is in the description of their
	 * tag.
	 */
	@Test
	public void tags_authorities() {
		// GIVEN
		Map<String, String> tags = root.path("tags").valueStream()
				.collect(toMap(t -> t.path("name").asString(), t -> t.path("description").asString()));

		// THEN
		for ( Entry<String, String> e : PATH_AUTHORITIES.entrySet() ) {
			// @formatter:off
			then(ops.entrySet().stream()
					.filter(op -> op.getKey().contains(" " + e.getKey() + "/"))
					.map(op -> op.getValue().path("tags").path(0).asString())
					.collect(toSet()))
				.as("Operations of %s documented", e.getKey())
				.isNotEmpty()
				.allSatisfy(tag -> {
					then(tags.get(tag))
						.as("Tag %s says that authority %s is needed", tag, e.getValue())
						.contains('`' + e.getValue() + '`')
						;
				})
				;
			// @formatter:on
		}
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
				then(node.path("tags").size())
					.as("%s has one tag", op)
					.isOne()
					;
				for ( JsonNode p : node.path("parameters") ) {
					then(isBlank(p.path("description")))
						.as("%s parameter %s has a description", op, p.path("name").asString())
						.isFalse()
						;
				}
				for ( Entry<String, JsonNode> prop : formBodyProperties(node).entrySet() ) {
					then(isBlank(prop.getValue().path("description")))
						.as("%s form field %s has a description", op, prop.getKey())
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
		// @formatter:on
	}

	/**
	 * An API explorer site fills in the required parameters from their
	 * examples, and cannot send a request without them.
	 */
	@Test
	public void operations_requiredParameterExamples() {
		// THEN
		// @formatter:off
		then(ops)
			.as("Operations documented")
			.isNotEmpty()
			.allSatisfy((op, node) -> {
				for ( JsonNode p : node.path("parameters") ) {
					if ( p.path("required").asBoolean(false) ) {
						then(p.has("example") || p.path("schema").has("example")
								|| p.path("schema").has("enum") || p.path("schema").has("default"))
							.as("%s required parameter %s has an example", op, p.path("name").asString())
							.isTrue()
							;
					}
				}
			})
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

	/**
	 * Get an operation's success response: {@code 200}, or {@code 201} for an
	 * operation that creates something.
	 */
	private static JsonNode successResponse(JsonNode op) {
		JsonNode responses = op.path("responses");
		return (responses.has("200") ? responses.path("200") : responses.path("201"));
	}

	@Test
	public void operations_successExamples() {
		// THEN
		// @formatter:off
		then(ops)
			.as("Operations documented")
			.isNotEmpty()
			.allSatisfy((op, node) -> {
				JsonNode content = successResponse(node).path("content");
				then(content.propertyNames())
					.as("%s has a success response with content", op)
					.isNotEmpty()
					;
				if ( content.valueStream().allMatch(mt -> "binary".equals(
						mt.path("schema").path("format").asString(""))) ) {
					// a file download, such as a certificate store
					return;
				}
				then(examples(content.path(MediaType.APPLICATION_JSON_VALUE)))
					.as("%s success response has a JSON example", op)
					.isNotEmpty()
					.as("%s success response JSON examples are JSON, not text", op)
					.allSatisfy(ex -> then(ex.isContainer()).isTrue())
					;
				then(content.path(MediaType.APPLICATION_JSON_VALUE).path("schema").path("$ref")
						.asString(""))
					.as("%s success response refers to a schema", op)
					.startsWith("#/components/schemas/")
					;
				for ( Entry<String, JsonNode> mt : content.properties() ) {
					if ( !mt.getKey().contains("json") && !mt.getKey().equals("text/csv") ) {
						then(examples(mt.getValue()))
							.as("%s success response %s has no JSON example", op, mt.getKey())
							.allSatisfy(ex -> then(ex.isContainer()).isFalse())
							;
					}
				}
			})
			;
		// @formatter:on
	}

	@Test
	public void operations_jsonRequestBodyExamples() {
		// THEN
		// @formatter:off
		then(ops)
			.as("Operations documented")
			.isNotEmpty()
			.allSatisfy((op, node) -> {
				JsonNode json = node.path("requestBody").path("content")
						.path(MediaType.APPLICATION_JSON_VALUE);
				if ( json.isMissingNode() ) {
					return;
				}
				then(examples(json))
					.as("%s JSON request body has an example", op)
					.isNotEmpty()
					.as("%s JSON request body examples are JSON, not text", op)
					.allSatisfy(ex -> then(ex.isContainer()).isTrue())
					;
			})
			;
		// @formatter:on
	}

	@Test
	public void operations_formRequestBodyExamples() {
		// THEN
		// @formatter:off
		then(ops)
			.as("Operations documented")
			.isNotEmpty()
			.allSatisfy((op, node) -> {
				JsonNode form = node.path("requestBody").path("content")
						.path(MediaType.APPLICATION_FORM_URLENCODED_VALUE);
				then(examples(form))
					.as("%s form examples are objects, so tools can show their fields", op)
					.allSatisfy(ex -> then(ex.isObject()).isTrue())
					.as("%s form example fields are documented", op)
					.allSatisfy(ex -> then(formBodyProperties(node)).containsKeys(
							ex.propertyNames().toArray(String[]::new)))
					;
			})
			;
		// @formatter:on
	}

	@Test
	public void operations_formRequestBodyExampleNames() {
		// THEN
		// @formatter:off
		then(ops)
			.as("Operations documented")
			.isNotEmpty()
			.allSatisfy((op, node) -> {
				JsonNode content = node.path("requestBody").path("content");
				JsonNode json = content.path(MediaType.APPLICATION_JSON_VALUE);
				if ( json.isMissingNode() ) {
					return;
				}
				then(json.path("examples").propertyNames())
					.as("%s form examples have the name of a JSON one, so tools can switch between them", op)
					.containsAll(content.path(MediaType.APPLICATION_FORM_URLENCODED_VALUE)
							.path("examples").propertyNames())
					;
			})
			;
		// @formatter:on
	}

	/**
	 * Get the properties of an operation's form request body, if it has one.
	 */
	private Map<String, JsonNode> formBodyProperties(JsonNode op) {
		return bodyProperties(op, MediaType.APPLICATION_FORM_URLENCODED_VALUE);
	}

	/**
	 * Get the properties of an operation's request body of a given media type,
	 * if it has one.
	 */
	private Map<String, JsonNode> bodyProperties(JsonNode op, String mediaType) {
		JsonNode schema = op.path("requestBody").path("content").path(mediaType).path("schema");
		String ref = schema.path("$ref").asString("");
		if ( ref.startsWith("#/components/schemas/") ) {
			schema = root.path("components").path("schemas")
					.path(ref.substring("#/components/schemas/".length()));
		}
		Map<String, JsonNode> result = new LinkedHashMap<>();
		for ( Entry<String, JsonNode> e : schema.path("properties").properties() ) {
			result.put(e.getKey(), e.getValue());
		}
		return result;
	}

	/**
	 * The handler methods that read any request parameter by themselves,
	 * because the names depend on another service.
	 */
	private static final Set<String> ANY_PARAMETER_HANDLERS = Set.of("listCloudControlDataValues",
			"listCloudDatumStreamDataValues");

	/**
	 * Test if a request parameter binds to a handler method argument.
	 *
	 * <p>
	 * A parameter binds when the handler has a {@code @RequestParam} of that
	 * name, or a command object argument with a writable property of that path,
	 * as Spring's data binder would set it. The {@link #ANY_PARAMETER_HANDLERS}
	 * bind all parameters.
	 * </p>
	 */
	private static boolean binds(HandlerMethod handler, String name) {
		if ( ANY_PARAMETER_HANDLERS.contains(handler.getMethod().getName()) ) {
			return true;
		}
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
					|| Principal.class.isAssignableFrom(type)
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
	public void operations_requestParametersBind() {
		// GIVEN
		Map<String, List<HandlerMethod>> handlers = handlers();

		// THEN
		// @formatter:off
		then(ops)
			.as("Operations documented")
			.isNotEmpty()
			.allSatisfy((op, node) -> {
				List<HandlerMethod> list = handlers.getOrDefault(op, List.of());
				then(list)
					.as("%s has a handler", op)
					.isNotEmpty()
					;
				List<String> names = new ArrayList<>();
				for ( JsonNode p : node.path("parameters") ) {
					if ( "query".equals(p.path("in").asString()) ) {
						names.add(p.path("name").asString());
					}
				}
				names.addAll(formBodyProperties(node).keySet());
				for ( String name : names ) {
					then(list)
						.as("%s request parameter %s binds to a handler", op, name)
						.anySatisfy(h -> then(binds(h, name)).isTrue())
						;
				}
			})
			;
		// @formatter:on
	}

	/**
	 * Test if the app's JSON mapper sets a property of a handler's request
	 * body.
	 */
	private boolean jsonBinds(HandlerMethod handler, String name) {
		for ( MethodParameter p : handler.getMethodParameters() ) {
			if ( !p.hasParameterAnnotation(RequestBody.class) ) {
				continue;
			}
			try {
				jsonMapper.readerFor(jsonMapper.constructType(p.getGenericParameterType()))
						.with(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
						.readValue("{\"%s\":null}".formatted(name));
			} catch ( UnrecognizedPropertyException e ) {
				return false;
			} catch ( RuntimeException e ) {
				// the property is known, but null is not a valid value
			}
			return true;
		}
		return false;
	}

	@Test
	public void operations_jsonRequestBodiesBind() {
		// GIVEN
		Map<String, List<HandlerMethod>> handlers = handlers();

		// THEN
		// @formatter:off
		then(ops)
			.as("Operations documented")
			.isNotEmpty()
			.allSatisfy((op, node) -> {
				for ( String name : bodyProperties(node, MediaType.APPLICATION_JSON_VALUE).keySet() ) {
					then(handlers.getOrDefault(op, List.of()))
						.as("%s JSON request body property %s binds to the handler's body", op, name)
						.anySatisfy(h -> then(jsonBinds(h, name)).isTrue())
						;
				}
			})
			;
		// @formatter:on
	}

	@Test
	public void schemas_stringExamplesAreText() {
		// GIVEN
		Map<String, JsonNode> examples = new LinkedHashMap<>();
		for ( Entry<String, JsonNode> s : root.path("components").path("schemas").properties() ) {
			for ( Entry<String, JsonNode> p : s.getValue().path("properties").properties() ) {
				if ( !"string".equals(p.getValue().path("type").asString("")) ) {
					continue;
				}
				if ( p.getValue().has("example") ) {
					examples.put(s.getKey() + "." + p.getKey(), p.getValue().path("example"));
				}
			}
		}

		// THEN
		// @formatter:off
		then(examples)
			.as("String properties have examples")
			.isNotEmpty()
			.allSatisfy((name, example) -> {
				then(example.isString())
					.as("%s example is text, even if the text is JSON", name)
					.isTrue()
					;
				then(example.asString())
					.as("%s example is not quoted", name)
					.doesNotStartWith("\"")
					;
			})
			;
		// @formatter:on
	}

	private String responseSchema(String op) {
		return successResponse(ops.get(op)).path("content").path(MediaType.APPLICATION_JSON_VALUE)
				.path("schema").path("$ref").asString("").replace("#/components/schemas/", "");
	}

	private List<String> parameterNames(String op) {
		List<String> result = new ArrayList<>();
		for ( JsonNode p : ops.get(op).path("parameters") ) {
			result.add(p.path("name").asString());
		}
		return result;
	}

	@Test
	public void securityToken_responses() {
		// THEN
		// @formatter:off
		then(responseSchema("GET /user/auth-tokens"))
			.as("List gives a list of tokens")
			.isEqualTo("SecurityTokenListResult")
			;
		then(responseSchema("GET /user/auth-tokens/find"))
			.as("Find gives a page of tokens")
			.isEqualTo("SecurityTokenPagedListResult")
			;
		then(responseSchema("POST /user/auth-tokens/generate/{type}"))
			.as("Generate gives the token with its secret")
			.isEqualTo("GeneratedSecurityTokenResult")
			;
		then(List.of(responseSchema("PATCH /user/auth-tokens/policy"),
				responseSchema("PUT /user/auth-tokens/policy")))
			.as("Policy updates give the token")
			.containsOnly("SecurityTokenResult")
			;
		then(List.of(responseSchema("POST /user/auth-tokens/info"),
				responseSchema("POST /user/auth-tokens/status"),
				responseSchema("DELETE /user/auth-tokens")))
			.as("Other updates give a result without data")
			.containsOnly("Result")
			;
		then(root.path("components").path("schemas").path("SecurityTokenPagedResults")
				.path("properties").path("results").path("items").path("$ref").asString(""))
			.as("Page results are tokens")
			.isEqualTo("#/components/schemas/SecurityToken")
			;
		then(root.path("components").path("schemas").path("GeneratedSecurityToken")
				.path("properties").propertyNames())
			.as("Generated token has the token properties and its secret")
			.contains("id", "authSecret", "status", "type", "policy")
			;
		// @formatter:on
	}

	@Test
	public void securityToken_requests() {
		// THEN
		// @formatter:off
		then(parameterNames("GET /user/auth-tokens/find"))
			.as("Find criteria exploded into the parameters that work")
			.containsExactly("identifier", "identifiers", "active", "tokenType", "tokenTypes",
					"orderBy")
			;
		for ( String op : List.of("POST /user/auth-tokens/info", "POST /user/auth-tokens/status") ) {
			then(parameterNames(op))
				.as("%s takes no query parameters", op)
				.isEmpty()
				;
			then(ops.get(op).path("requestBody").path("content").propertyNames())
				.as("%s takes a form body", op)
				.containsExactly(MediaType.APPLICATION_FORM_URLENCODED_VALUE)
				;
		}
		then(formBodyProperties(ops.get("POST /user/auth-tokens/info")).keySet())
			.as("Info form fields")
			.containsExactly("tokenId", "name", "description")
			;
		then(formBodyProperties(ops.get("POST /user/auth-tokens/status")).keySet())
			.as("Status form fields")
			.containsExactly("tokenId", "status")
			;
		for ( String op : List.of("POST /user/auth-tokens/generate/{type}",
				"PATCH /user/auth-tokens/policy", "PUT /user/auth-tokens/policy") ) {
			then(ops.get(op).path("requestBody").path("content")
					.path(MediaType.APPLICATION_JSON_VALUE).path("schema").path("$ref").asString(""))
				.as("%s takes a security policy", op)
				.isEqualTo("#/components/schemas/SecurityPolicy")
				;
		}
		then(root.path("components").path("schemas").path("SecurityPolicy").path("properties")
				.path("notAfter").path("type").asString(""))
			.as("Policy expiry is epoch milliseconds")
			.isEqualTo("integer")
			;
		// @formatter:on
	}

	private String requestSchema(String op) {
		return ops.get(op).path("requestBody").path("content").path(MediaType.APPLICATION_JSON_VALUE)
				.path("schema").path("$ref").asString("").replace("#/components/schemas/", "");
	}

	private JsonNode schema(String name) {
		return root.path("components").path("schemas").path(name);
	}

	private String formSchema(String op) {
		return ops.get(op).path("requestBody").path("content")
				.path(MediaType.APPLICATION_FORM_URLENCODED_VALUE).path("schema").path("$ref")
				.asString("").replace("#/components/schemas/", "");
	}

	@Test
	public void node_operations() {
		// GIVEN
		JsonNode download = successResponse(ops.get("GET /nodes/cert/{nodeId}"));

		// THEN
		// @formatter:off
		then(responseSchema("GET /nodes"))
			.as("List gives a page of nodes")
			.isEqualTo("UserNodePagedListResult")
			;
		then(responseSchema("GET /nodes/archived"))
			.as("Archived list gives a list of nodes")
			.isEqualTo("UserNodeListResult")
			;
		then(responseSchema("GET /nodes/pending"))
			.as("Pending list gives a page of invitations")
			.isEqualTo("UserNodeConfirmationPagedListResult")
			;
		then(responseSchema("GET /nodes/find"))
			.as("Find gives a page of node information")
			.isEqualTo("UserNodeInfoPagedListResult")
			;
		then(parameterNames("GET /nodes/find"))
			.as("Find criteria exploded into the parameters that work")
			.containsExactly("nodeId", "nodeIds", "name", "names", "locationId", "locationIds",
					"location.country", "location.timeZoneId", "orderBy", "max", "offset")
			;
		then(formSchema("POST /nodes/archived"))
			.as("Archived update takes a form")
			.isEqualTo("NodeArchivedStatusInput")
			;
		then(formSchema("POST /nodes/create-cert"))
			.as("Create takes a form")
			.isEqualTo("NodeCreateInput")
			;
		then(responseSchema("POST /nodes/create-cert"))
			.as("Create gives the node")
			.isEqualTo("UserNodeResult")
			;
		then(download.path("content").propertyNames())
			.as("Download gives only a PKCS#12 store")
			.containsExactly("application/x-pkcs12")
			;
		then(download.path("content").path("application/x-pkcs12").path("schema").path("format")
				.asString(""))
			.as("Download is binary")
			.isEqualTo("binary")
			;
		then(download.path("headers").propertyNames())
			.as("Download suggests a file name")
			.contains("Content-Disposition")
			;
		then(List.of(formSchema("POST /nodes/cert/{nodeId}"),
				formSchema("POST /nodes/cert/renew/{nodeId}")))
			.as("Certificate view and renew take the password in a form")
			.containsOnly("NodeCertificatePasswordInput")
			;
		then(List.of(responseSchema("POST /nodes/cert/{nodeId}"),
				responseSchema("POST /nodes/cert/renew/{nodeId}")))
			.as("Certificate view and renew give the details without a result envelope")
			.containsOnly("UserNodeCertificateDetails")
			;
		// @formatter:on
	}

	@Test
	public void nodeMetadata_operations() {
		// THEN
		// @formatter:off
		then(responseSchema("GET /nodes/meta"))
			.as("List gives a page of metadata")
			.isEqualTo("NodeMetadataPagedListResult")
			;
		then(parameterNames("GET /nodes/meta"))
			.as("List criteria as SolarQuery's")
			.containsExactly("nodeId", "nodeIds", "metadataFilter", "max", "offset",
					"sorts[0].sortKey", "sorts[0].descending", "sorts[1].sortKey",
					"sorts[1].descending")
			;
		then(responseSchema("GET /nodes/meta/{nodeId}"))
			.as("View gives the metadata")
			.isEqualTo("NodeMetadataResult")
			;
		then(List.of(requestSchema("POST /nodes/meta/{nodeId}"),
				requestSchema("PUT /nodes/meta/{nodeId}")))
			.as("Add and store take general metadata")
			.containsOnly("GeneralMetadata")
			;
		then(List.of(responseSchema("POST /nodes/meta/{nodeId}"),
				responseSchema("PUT /nodes/meta/{nodeId}"),
				responseSchema("DELETE /nodes/meta/{nodeId}")))
			.as("Writes give a result without data")
			.containsOnly("Result")
			;
		// @formatter:on
	}

	@Test
	public void operations_tokenOptional() {
		// WHEN
		List<String> optional = ops.entrySet().stream()
				.filter(e -> e.getValue().path("security").valueStream().anyMatch(JsonNode::isEmpty))
				.map(Entry::getKey).toList();

		// THEN
		// @formatter:off
		then(optional)
			.as("Only operations that read public data can be called without a token")
			.containsExactlyInAnyOrder(
					"GET /config",
					"GET /datum/meta/{nodeId}",
					"GET /datum/meta/{nodeId}/{sourceId}",
					"GET /location/meta",
					"GET /location/meta/{locationId}",
					"GET /location/meta/{locationId}/{sourceId}",
					"GET /user/billing/costs",
					"GET /user/billing/systemInfo")
			;
		// @formatter:on
	}

	@Test
	public void datumMetadata_operations() {
		// GIVEN
		final String nodePath = "/datum/meta/{nodeId}";
		final String sourcePath = nodePath + "/{sourceId}";

		// THEN
		// @formatter:off
		then(List.of(responseSchema("GET " + nodePath), responseSchema("GET " + sourcePath)))
			.as("Reads give a page of metadata")
			.containsOnly("NodeSourceMetadataPagedListResult")
			;
		then(parameterNames("GET " + nodePath))
			.as("Read criteria as SolarQuery's")
			.containsExactly("nodeId", "sourceId", "includeStreamAliases")
			;
		for ( String method : List.of("POST", "PUT", "DELETE") ) {
			then(parameterNames(method + " " + nodePath))
				.as("%s takes the source as a query parameter", method)
				.containsExactly("nodeId", "sourceId")
				;
			then(ops.get(method + " " + nodePath).path("parameters").valueStream()
					.allMatch(p -> p.path("required").asBoolean()))
				.as("%s requires the source", method)
				.isTrue()
				;
			then(ops.get(method + " " + nodePath).path("servers").valueStream()
					.map(s -> s.path("url").asString()).toList())
				.as("%s has only the secure path", method)
				.containsExactly("/solaruser/api/v1/sec")
				;
			then(List.of(responseSchema(method + " " + nodePath),
					responseSchema(method + " " + sourcePath)))
				.as("%s gives a result without data", method)
				.containsOnly("Result")
				;
		}
		for ( String method : List.of("GET", "POST", "PUT", "DELETE") ) {
			then(ops.get(method + " " + nodePath).path("deprecated").asBoolean(false))
				.as("%s with the source as a query parameter is current", method)
				.isFalse()
				;
			then(ops.get(method + " " + sourcePath).path("deprecated").asBoolean(false))
				.as("%s with the source in the path is deprecated", method)
				.isTrue()
				;
		}
		then(List.of(requestSchema("POST " + nodePath), requestSchema("PUT " + nodePath),
				requestSchema("POST " + sourcePath), requestSchema("PUT " + sourcePath)))
			.as("Add and store take general metadata")
			.containsOnly("GeneralMetadata")
			;
		// @formatter:on
	}

	@Test
	public void locationMetadata_operations() {
		// THEN
		// @formatter:off
		then(ops.keySet())
			.as("Only reads documented, as only administrators can write, under one search path")
			.filteredOn(k -> k.contains("/location/meta") && !k.contains("/request"))
			.containsExactlyInAnyOrder("GET /location/meta", "GET /location/meta/{locationId}",
					"GET /location/meta/{locationId}/{sourceId}")
			;
		then(ops.get("GET /location/meta").path("operationId").asString())
			.as("Operation ID has no suffix for the other search path")
			.isEqualTo("locationDatumMetadataList")
			;
		then(List.of(responseSchema("GET /location/meta"),
				responseSchema("GET /location/meta/{locationId}"),
				responseSchema("GET /location/meta/{locationId}/{sourceId}")))
			.as("Reads give a page of metadata")
			.containsOnly("LocationSourceMetadataPagedListResult")
			;
		then(parameterNames("GET /location/meta"))
			.as("Search criteria as SolarQuery's")
			.containsExactly("query", "locationId", "locationIds", "sourceId", "sourceIds", "tags",
					"location.country", "location.region", "location.stateOrProvince",
					"location.locality", "location.postalCode", "location.timeZoneId", "max",
					"offset", "sorts[0].sortKey", "sorts[0].descending", "sorts[1].sortKey",
					"sorts[1].descending")
			;
		then(parameterNames("GET /location/meta/{locationId}"))
			.as("List criteria as SolarQuery's")
			.containsExactly("locationId", "sourceId", "sorts[0].sortKey", "sorts[0].descending",
					"sorts[1].sortKey", "sorts[1].descending")
			;
		then(ops.get("GET /location/meta/{locationId}").path("deprecated").asBoolean(false))
			.as("List with the source as a query parameter is current")
			.isFalse()
			;
		then(ops.get("GET /location/meta/{locationId}/{sourceId}").path("deprecated").asBoolean(false))
			.as("View with the source in the path is deprecated")
			.isTrue()
			;
		// @formatter:on
	}

	@Test
	public void locationRequest_operations() {
		// GIVEN
		final String listPath = "/location/meta/request";
		final String itemPath = listPath + "/{id}";

		// THEN
		// @formatter:off
		then(ops.keySet())
			.as("All methods documented")
			.filteredOn(k -> k.contains(listPath))
			.containsExactlyInAnyOrder("GET " + listPath, "POST " + listPath, "GET " + itemPath,
					"POST " + itemPath, "DELETE " + itemPath)
			;
		then(ops.entrySet().stream().filter(e -> e.getKey().contains(listPath))
				.flatMap(e -> e.getValue().path("servers").valueStream())
				.map(s -> s.path("url").asString()).toList())
			.as("Methods have only the secure path")
			.containsOnly("/solaruser/api/v1/sec")
			;
		then(parameterNames("GET " + listPath))
			.as("List criteria exploded into the parameters that work")
			.containsExactly("requestStatus", "requestStatuses", "location.name", "locationId",
					"locationIds")
			;
		then(responseSchema("GET " + listPath))
			.as("List gives a page of requests")
			.isEqualTo("LocationRequestPagedListResult")
			;
		then(List.of(responseSchema("POST " + listPath), responseSchema("GET " + itemPath),
				responseSchema("POST " + itemPath)))
			.as("Submit, view, and update give the request")
			.containsOnly("LocationRequestResult")
			;
		then(responseSchema("DELETE " + itemPath))
			.as("Delete gives a result without data")
			.isEqualTo("Result")
			;
		then(List.of(requestSchema("POST " + listPath), requestSchema("POST " + itemPath)))
			.as("Submit and update take the request details")
			.containsOnly("LocationRequestInfoInput")
			;
		then(schema("LocationRequestInfoInput").path("required").valueStream()
				.map(JsonNode::asString))
			.as("Required request details")
			.containsExactlyInAnyOrder("sourceId", "features", "location")
			;
		for ( String name : List.of("LocationRequestInfoInput", "LocationRequestInfo") ) {
			then(schema(name).path("properties").propertyNames())
				.as("%s has no location ID, which administrators assign to the request", name)
				.containsExactly("sourceId", "features", "location")
				;
		}
		then(schema("LocationRequestLocationInput").path("required").valueStream()
				.map(JsonNode::asString))
			.as("Required location details")
			.containsExactlyInAnyOrder("name", "country", "locality", "zone")
			;
		then(schema("LocationRequest").path("properties").path("data").path("$ref").asString(""))
			.as("Request has its details as an object, not text")
			.isEqualTo("#/components/schemas/LocationRequestInfo")
			;
		// @formatter:on
	}

	@Test
	public void datumStreamMetadata_operations() {
		// GIVEN
		final String path = "/datum/stream/meta/node/{streamId}";

		// THEN
		// @formatter:off
		then(ops.keySet())
			.as("Methods documented with the stream ID in the path only")
			.filteredOn(k -> k.contains("/datum/stream/meta"))
			.containsExactlyInAnyOrder("GET " + path, "POST " + path, "PATCH " + path)
			;
		then(List.of(ops.get("GET " + path).path("operationId").asString(),
				ops.get("POST " + path).path("operationId").asString(),
				ops.get("PATCH " + path).path("operationId").asString()))
			.as("Operation IDs not changed by the form with the stream ID as a parameter")
			.containsExactly("datumStreamMetadataView", "datumStreamMetadataUpdate",
					"datumStreamMetadataUpdateIds")
			;
		then(List.of(responseSchema("GET " + path), responseSchema("POST " + path)))
			.as("View and update give the stream metadata")
			.containsOnly("DatumStreamMetadataResult")
			;
		then(responseSchema("PATCH " + path))
			.as("ID update gives the stream IDs")
			.isEqualTo("DatumStreamMetadataIdResult")
			;
		for ( String method : List.of("POST", "PATCH") ) {
			then(parameterNames(method + " " + path))
				.as("%s fields are in the form body, not parameters", method)
				.containsExactly("streamId")
				;
		}
		then(formSchema("PATCH " + path))
			.as("ID update takes the IDs")
			.isEqualTo("DatumStreamMetadataIdsInput")
			;
		then(formSchema("POST " + path))
			.as("Update takes the IDs and property names")
			.isEqualTo("DatumStreamMetadataInput")
			;
		then(schema("DatumStreamMetadataInput").path("properties").propertyNames())
			.as("Update fields")
			.containsExactly("nodeId", "sourceId", "i", "a", "s")
			;
		for ( String prop : List.of("i", "a", "s") ) {
			then(schema("DatumStreamMetadataInput").path("properties").path(prop).path("type").asString())
				.as("%s documented as delimited text, not an array a client could fill in as JSON", prop)
				.isEqualTo("string")
				;
		}
		then(schema("DatumStreamMetadataIdsInput").path("properties").path("sourceId").path("maxLength")
				.asInt())
			.as("Source ID limited")
			.isEqualTo(64)
			;
		// @formatter:on
	}

	@Test
	public void datumStreamAlias_operations() {
		// GIVEN
		final String listPath = "/datum/stream/alias";
		final String itemPath = listPath + "/{aliasId}";
		final String bulkPath = listPath + "/bulk";

		// THEN
		// @formatter:off
		then(ops.keySet())
			.as("All alias methods documented")
			.filteredOn(k -> k.contains(listPath) && !k.contains("/grants"))
			.containsExactlyInAnyOrder("GET " + listPath, "POST " + listPath, "DELETE " + listPath,
					"POST " + bulkPath, "GET " + itemPath, "PUT " + itemPath, "DELETE " + itemPath)
			;
		then(parameterNames("GET " + listPath))
			.as("List criteria exploded into the parameters that work")
			.containsExactly("nodeId", "nodeIds", "sourceId", "sourceIds", "streamId", "streamIds",
					"streamAliasMatchType", "withoutTotalResultsCount", "max", "offset")
			;
		then(parameterNames("DELETE " + listPath))
			.as("Delete criteria exploded into the parameters that work")
			.containsExactly("nodeId", "nodeIds", "sourceId", "sourceIds", "streamId", "streamIds",
					"streamAliasMatchType")
			;
		then(responseSchema("GET " + listPath))
			.as("List gives a page of aliases")
			.isEqualTo("DatumStreamAliasPagedListResult")
			;
		then(ops.get("GET " + listPath).path("responses").path("200").path("content").propertyNames())
			.as("List offers CSV")
			.contains("text/csv")
			;
		then(List.of(responseSchema("POST " + listPath), responseSchema("GET " + itemPath),
				responseSchema("PUT " + itemPath)))
			.as("Create, view, and update give the alias")
			.containsOnly("DatumStreamAliasResult")
			;
		then(responseSchema("POST " + bulkPath))
			.as("Bulk create gives a list of aliases")
			.isEqualTo("DatumStreamAliasListResult")
			;
		then(List.of(responseSchema("DELETE " + listPath), responseSchema("DELETE " + itemPath)))
			.as("Deletes give a result without data")
			.containsOnly("Result")
			;
		then(ops.get("POST " + listPath).path("responses").propertyNames())
			.as("Create responds with 201 only")
			.contains("201")
			.doesNotContain("200")
			;
		then(List.of(requestSchema("POST " + listPath), requestSchema("PUT " + itemPath)))
			.as("Create and update take the alias details")
			.containsOnly("DatumStreamAliasInput")
			;
		then(schema("DatumStreamAliasInput").path("required").valueStream().map(JsonNode::asString))
			.as("Required alias details")
			.containsExactlyInAnyOrder("objectId", "sourceId", "originalObjectId", "originalSourceId")
			;
		// @formatter:on
	}

	@Test
	public void datumStreamAliasGrant_operations() {
		// GIVEN
		final String listPath = "/datum/stream/alias/grants";
		final String itemPath = listPath + "/{grantId}";
		final String enablePath = itemPath + "/enabled/{enabled}";
		final String receivedPath = listPath + "/received";
		final String streamsPath = receivedPath + "/streams";

		// THEN
		// @formatter:off
		then(ops.keySet())
			.as("All grant methods documented")
			.filteredOn(k -> k.contains(listPath))
			.containsExactlyInAnyOrder("GET " + listPath, "POST " + listPath, "GET " + receivedPath,
					"GET " + streamsPath, "GET " + itemPath, "PUT " + itemPath, "DELETE " + itemPath,
					"POST " + enablePath)
			;
		then(parameterNames("GET " + listPath))
			.as("List criteria exploded into the parameters that work")
			.containsExactly("grantId", "grantIds", "granteeId", "granteeIds", "enabled", "max",
					"offset")
			;
		then(parameterNames("GET " + receivedPath))
			.as("Received list criteria do not include the grantee or enabled criteria it ignores")
			.containsExactly("userId", "userIds", "grantId", "grantIds", "max", "offset")
			;
		then(parameterNames("GET " + streamsPath))
			.as("Stream list also takes the node to create the aliases on")
			.containsExactly("objectId", "userId", "userIds", "grantId", "grantIds", "max", "offset")
			;
		then(List.of(responseSchema("GET " + listPath), responseSchema("GET " + receivedPath)))
			.as("Lists give a page of grants")
			.containsOnly("DatumStreamAliasGrantPagedListResult")
			;
		then(responseSchema("GET " + streamsPath))
			.as("Stream list gives a page of streams")
			.isEqualTo("DatumStreamAliasGrantStreamPagedListResult")
			;
		then(List.of(responseSchema("POST " + listPath), responseSchema("GET " + itemPath),
				responseSchema("PUT " + itemPath), responseSchema("POST " + enablePath)))
			.as("Create, view, update, and enable give the grant")
			.containsOnly("DatumStreamAliasGrantResult")
			;
		then(responseSchema("DELETE " + itemPath))
			.as("Delete gives a result without data")
			.isEqualTo("Result")
			;
		then(List.of(requestSchema("POST " + listPath), requestSchema("PUT " + itemPath)))
			.as("Create and update take the grant details")
			.containsOnly("DatumStreamAliasGrantInput")
			;
		then(schema("DatumStreamAliasGrantInput").path("properties").propertyNames())
			.as("Grant details without the validation method")
			.containsExactlyInAnyOrder("enabled", "allowPublic", "granteeId", "nodeIds", "sourceIds")
			;
		// @formatter:on
	}

	@Test
	public void datumAuxiliary_operations() {
		// GIVEN
		final String path = "/datum/auxiliary";
		final String itemPath = path + "/{type}/{nodeId}/{date}/{sourceId}";

		// THEN
		// @formatter:off
		then(ops.keySet())
			.as("All auxiliary methods documented, with one operation for each path and method")
			.filteredOn(k -> k.contains(path))
			.containsExactlyInAnyOrder("GET " + path, "POST " + path, "DELETE " + path,
					"POST " + path + "/move", "GET " + itemPath, "DELETE " + itemPath)
			;
		then(ops.keySet().stream().filter(k -> k.contains(path)
				&& ops.get(k).path("deprecated").asBoolean(false)))
			.as("Methods with the source ID in the path are deprecated")
			.containsExactlyInAnyOrder("GET " + itemPath, "DELETE " + itemPath)
			;
		then(parameterNames("GET " + path))
			.as("List criteria exploded into the parameters that work, with those of a single record")
			.containsExactly("nodeId", "nodeIds", "sourceId", "sourceIds", "startDate", "endDate",
					"localStartDate", "localEndDate", "type", "metadataFilter",
					"withoutTotalResultsCount", "max", "offset", "sorts[0].sortKey",
					"sorts[0].descending", "sorts[1].sortKey", "sorts[1].descending", "date")
			;
		then(ops.get("GET " + path).path("parameters").valueStream())
			.as("No parameter is required, as a list and a single record need different ones")
			.noneMatch(p -> p.path("required").asBoolean(false))
			;
		then(responseSchema("GET " + path))
			.as("List gives a page of records, or a single record")
			.isEqualTo("DatumAuxiliaryFindResult")
			;
		then(schema("DatumAuxiliaryFindResult").path("properties").path("data").path("oneOf")
				.valueStream().map(n -> n.path("$ref").asString()))
			.as("Data is a page of records, or a single record")
			.containsExactly("#/components/schemas/DatumAuxiliaryPagedResults",
					"#/components/schemas/DatumAuxiliary")
			;
		then(responseSchema("GET " + itemPath))
			.as("View gives a record")
			.isEqualTo("DatumAuxiliaryResult")
			;
		then(parameterNames("DELETE " + path))
			.as("Delete takes the record ID")
			.containsExactlyInAnyOrder("type", "nodeId", "date", "sourceId")
			;
		then(responseSchema("POST " + path + "/move"))
			.as("Move gives a flag")
			.isEqualTo("BooleanResult")
			;
		then(List.of(responseSchema("POST " + path), responseSchema("DELETE " + path),
				responseSchema("DELETE " + itemPath)))
			.as("Store and deletes give a result without data")
			.containsOnly("Result")
			;
		// @formatter:on
	}

	@Test
	public void datumAuxiliary_requests() {
		// GIVEN
		final String path = "/datum/auxiliary";
		final String movePath = path + "/move";

		// THEN
		// @formatter:off
		for ( String op : List.of("POST " + path, "POST " + movePath) ) {
			then(ops.get(op).path("requestBody").path("content").propertyNames())
				.as("%s takes JSON or a form", op)
				.containsExactly(MediaType.APPLICATION_JSON_VALUE,
						MediaType.APPLICATION_FORM_URLENCODED_VALUE)
				;
			then(parameterNames(op))
				.as("%s fields are in the body, not parameters", op)
				.isEmpty()
				;
		}
		then(List.of(requestSchema("POST " + path), formSchema("POST " + path),
				requestSchema("POST " + movePath), formSchema("POST " + movePath)))
			.as("Request schemas")
			.containsExactly("DatumAuxiliaryInput", "DatumAuxiliaryFormParameters",
					"DatumAuxiliaryMoveInput", "DatumAuxiliaryMoveFormParameters")
			;
		then(schema("DatumAuxiliaryInput").path("properties").propertyNames())
			.as("JSON has samples as objects, without the text fields of a form")
			.containsExactly("created", "nodeId", "sourceId", "type", "notes", "final", "start", "meta")
			;
		then(schema("DatumAuxiliaryFormParameters").path("properties").propertyNames())
			.as("Form has samples as text")
			.containsExactly("created", "nodeId", "sourceId", "type", "notes", "sampleJsonFinal",
					"sampleJsonStart", "metaJson")
			;
		for ( String name : List.of("DatumAuxiliaryInput", "DatumAuxiliaryFormParameters") ) {
			then(schema(name).path("required").valueStream().map(JsonNode::asString))
				.as("%s has the same required properties as the handler", name)
				.containsExactlyInAnyOrder("created", "nodeId", "sourceId")
				;
			then(schema(name).path("properties").path("sourceId").path("maxLength").asInt())
				.as("%s source ID limited", name)
				.isEqualTo(64)
				;
			then(schema(name).path("properties").path("type").path("default").asString())
				.as("%s type has a default", name)
				.isEqualTo("Reset")
				;
		}
		then(schema("DatumAuxiliaryMoveInput").path("required").valueStream().map(JsonNode::asString))
			.as("Both records required")
			.containsExactlyInAnyOrder("from", "to")
			;
		then(schema("DatumAuxiliaryMoveFormParameters").path("required").valueStream()
				.map(JsonNode::asString))
			.as("Both record IDs required")
			.containsExactlyInAnyOrder("from.created", "from.nodeId", "from.sourceId", "to.created",
					"to.nodeId", "to.sourceId")
			;
		// @formatter:on
	}

	@Test
	public void datumMaintenance_operations() {
		// GIVEN
		final String path = "/datum/maint/agg/stale";

		// THEN
		// @formatter:off
		then(ops.keySet())
			.as("Methods documented without the mark-stale alias")
			.filteredOn(k -> k.contains("/datum/maint"))
			.containsExactlyInAnyOrder("GET " + path, "POST " + path)
			;
		then(parameterNames("GET " + path))
			.as("List criteria exploded into the parameters that work")
			.containsExactly("nodeId", "nodeIds", "sourceId", "sourceIds", "startDate", "endDate",
					"localStartDate", "localEndDate", "type", "withoutTotalResultsCount", "max",
					"offset", "sorts[0].sortKey", "sorts[0].descending", "sorts[1].sortKey",
					"sorts[1].descending")
			;
		then(responseSchema("GET " + path))
			.as("List gives a page of stale aggregates")
			.isEqualTo("StaleDatumAggregatePagedListResult")
			;
		then(schema("StaleDatumAggregate").path("properties").propertyNames())
			.as("Stale aggregate has the properties of the response")
			.containsExactly("nodeId", "sourceId", "startDate", "kind", "created")
			;
		then(ops.get("POST " + path).path("operationId").asString())
			.as("Operation ID not changed by the alias")
			.isEqualTo("staleDatumAggregateMark")
			;
		then(parameterNames("POST " + path))
			.as("Mark fields are in the form body, not parameters")
			.isEmpty()
			;
		then(formSchema("POST " + path))
			.as("Mark takes criteria")
			.isEqualTo("StaleDatumAggregateMarkParameters")
			;
		then(schema("StaleDatumAggregateMarkParameters").path("properties").propertyNames())
			.as("Mark fields")
			.containsExactly("nodeId", "nodeIds", "sourceId", "sourceIds", "startDate", "endDate",
					"localStartDate", "localEndDate", "type")
			;
		for ( String prop : List.of("nodeIds", "sourceIds") ) {
			then(schema("StaleDatumAggregateMarkParameters").path("properties").path(prop).path("type")
					.asString())
				.as("%s documented as delimited text, not an array a client could fill in as JSON", prop)
				.isEqualTo("string")
				;
		}
		then(responseSchema("POST " + path))
			.as("Mark gives a result without data")
			.isEqualTo("Result")
			;
		// @formatter:on
	}

	@Test
	public void nodeInstruction_operations() {
		// GIVEN
		final String path = "/instr";

		// THEN
		// @formatter:off
		then(ops.keySet())
			.as("All instruction methods documented, with one operation for each path and method")
			.filteredOn(k -> k.matches("[A-Z]+ /instr(/.*)?"))
			.containsExactlyInAnyOrder("GET " + path, "GET " + path + "/view",
					"GET " + path + "/viewActive", "GET " + path + "/viewPending",
					"POST " + path + "/add", "POST " + path + "/add/{topic}", "POST " + path + "/exec",
					"POST " + path + "/exec/{topic}", "POST " + path + "/updateState")
			;
		then(parameterNames("GET " + path))
			.as("List criteria exploded into the parameters that work")
			.containsExactly("nodeId", "nodeIds", "instructionIds", "state", "states", "startDate",
					"endDate")
			;
		then(parameterNames("GET " + path + "/view"))
			.as("View takes one or many IDs")
			.containsExactly("id", "ids")
			;
		for ( String op : List.of("GET " + path + "/viewActive", "GET " + path + "/viewPending") ) {
			then(parameterNames(op))
				.as("%s takes one or many node IDs", op)
				.containsExactly("nodeId", "nodeIds")
				;
		}
		for ( String op : List.of("GET " + path, "GET " + path + "/view", "GET " + path + "/viewActive",
				"GET " + path + "/viewPending") ) {
			then(ops.get(op).path("parameters").valueStream())
				.as("%s has no required parameter, as there is a choice", op)
				.noneMatch(p -> p.path("required").asBoolean(false))
				;
			then(successResponse(ops.get(op)).path("content").propertyNames())
				.as("%s gives JSON or CBOR, as other types are not supported or have another form", op)
				.containsExactly(MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_CBOR_VALUE)
				;
		}
		then(List.of(responseSchema("GET " + path), responseSchema("GET " + path + "/viewActive"),
				responseSchema("GET " + path + "/viewPending")))
			.as("Lists give a list of instructions")
			.containsOnly("NodeInstructionListResult")
			;
		then(List.of(responseSchema("GET " + path + "/view"), responseSchema("POST " + path + "/add"),
				responseSchema("POST " + path + "/exec")))
			.as("View, queue, and execute give one instruction or a list")
			.containsOnly("NodeInstructionFindResult")
			;
		then(schema("NodeInstructionFindResult").path("properties").path("data").path("oneOf"))
			.as("Data is one instruction, or a list of them")
			.isEqualTo(MAPPER.readTree("""
					[
						{"$ref":"#/components/schemas/NodeInstruction"},
						{"type":"array", "items":{"$ref":"#/components/schemas/NodeInstruction"}}
					]
					"""))
			;
		then(schema("NodeInstruction").path("properties").propertyNames())
			.as("Instruction properties are those of the serialized form")
			.containsExactly("id", "created", "nodeId", "topic", "instructionDate", "state",
					"statusDate", "expirationDate", "parameters", "resultParameters")
			;
		// @formatter:on
	}

	@Test
	public void nodeInstruction_requests() {
		// THEN
		// @formatter:off
		for ( String path : List.of("/instr/add", "/instr/exec") ) {
			for ( boolean topic : new boolean[] { false, true } ) {
				final String op = "POST " + path + (topic ? "/{topic}" : "");
				final List<String> params = new ArrayList<>();
				if ( topic ) {
					params.add("topic");
				}
				if ( path.equals("/instr/exec") ) {
					params.add("resultMaxWait");
				}
				then(parameterNames(op))
					.as("%s has only the topic path variable and wait time as parameters", op)
					.containsExactlyElementsOf(params)
					;
				then(ops.get(op).path("requestBody").path("content").propertyNames())
					.as("%s takes JSON or a form", op)
					.containsExactly(MediaType.APPLICATION_JSON_VALUE,
							MediaType.APPLICATION_FORM_URLENCODED_VALUE)
					;
				then(requestSchema(op))
					.as("%s JSON has the topic, unless it is in the path", op)
					.isEqualTo(topic ? "TopicInstructionInput" : "NodeInstructionInput")
					;
				then(formSchema(op))
					.as("%s form has the topic, unless it is in the path", op)
					.isEqualTo(topic ? "TopicInstructionFormParameters" : "NodeInstructionFormParameters")
					;
			}
		}
		then(schema("NodeInstructionInput").path("required").valueStream().map(JsonNode::asString))
			.as("JSON requires a node and topic")
			.containsExactlyInAnyOrder("nodeId", "topic")
			;
		then(schema("NodeInstructionFormParameters").path("required").valueStream()
				.map(JsonNode::asString))
			.as("Form requires a topic only, as there is a choice of node parameters")
			.containsExactly("topic")
			;
		then(formBodyProperties(ops.get("POST /instr/add")).keySet())
			.as("Form has indexed instruction parameters")
			.containsExactly("nodeId", "nodeIds", "topic", "expirationDate", "parameters[0].name",
					"parameters[0].value", "parameters[1].name", "parameters[1].value")
			;
		then(parameterNames("POST /instr/updateState"))
			.as("State update fields are in the body, not parameters")
			.isEmpty()
			;
		then(formBodyProperties(ops.get("POST /instr/updateState")).keySet())
			.as("State update takes a form with the IDs or the criteria that work")
			.containsExactly("state", "id", "ids", "nodeId", "nodeIds", "instructionId",
					"instructionIds", "states", "startDate", "endDate")
			;
		// @formatter:on
	}

	@Test
	public void instructionTask_operations() {
		// GIVEN
		final String path = "/user/instr";
		final String tasksPath = path + "/tasks";
		final String taskPath = tasksPath + "/{taskId}";

		// THEN
		// @formatter:off
		then(ops.keySet())
			.as("All instruction task methods documented")
			.filteredOn(k -> k.contains(path))
			.containsExactlyInAnyOrder("POST " + path + "/simulate", "GET " + tasksPath,
					"POST " + tasksPath, "GET " + taskPath, "PUT " + taskPath, "DELETE " + taskPath,
					"POST " + taskPath + "/state", "POST " + taskPath + "/enabled/{enabled}")
			;
		then(parameterNames("GET " + tasksPath))
			.as("List criteria exploded into the parameters that work")
			.containsExactly("nodeId", "nodeIds", "topic", "topics", "taskId", "taskIds",
					"claimableJobStates", "max", "offset")
			;
		then(responseSchema("GET " + tasksPath))
			.as("List gives a page of tasks")
			.isEqualTo("InstructionTaskPagedListResult")
			;
		then(List.of(responseSchema("POST " + tasksPath), responseSchema("GET " + taskPath),
				responseSchema("PUT " + taskPath), responseSchema("POST " + taskPath + "/state")))
			.as("Create, view, and updates give a task")
			.containsOnly("InstructionTaskResult")
			;
		then(List.of(responseSchema("DELETE " + taskPath),
				responseSchema("POST " + taskPath + "/enabled/{enabled}")))
			.as("Delete and enable give a result without data")
			.containsOnly("Result")
			;
		then(responseSchema("POST " + path + "/simulate"))
			.as("Simulate gives the simulation results")
			.isEqualTo("InstructionTaskSimulationResult")
			;
		then(schema("InstructionTaskSimulation").path("properties").propertyNames())
			.as("Simulation results include why the task failed")
			.containsExactly("task", "instruction", "events", "expressionResults", "message")
			;
		then(ops.get("POST " + tasksPath).path("responses").path("201").path("headers").propertyNames())
			.as("Create gives the location of the task")
			.containsExactly("Location")
			;
		then(List.of(requestSchema("POST " + tasksPath), requestSchema("POST " + path + "/simulate")))
			.as("Create and simulate take a task")
			.containsOnly("InstructionTaskInput")
			;
		then(requestSchema("PUT " + taskPath))
			.as("Update takes a task and the states it is updated in")
			.isEqualTo("InstructionTaskUpdateInput")
			;
		then(requestSchema("POST " + taskPath + "/state"))
			.as("State update takes a state")
			.isEqualTo("InstructionTaskStateInput")
			;
		then(schema("InstructionTaskInput").path("required").valueStream().map(JsonNode::asString))
			.as("Task requires the properties without a default")
			.containsExactlyInAnyOrder("name", "nodeId", "topic", "schedule", "state", "executeAt")
			;
		then(schema("InstructionTaskUpdateInput").path("required"))
			.as("Update requires the same properties")
			.isEqualTo(schema("InstructionTaskInput").path("required"))
			;
		then(schema("InstructionTaskUpdateInput").path("properties").propertyNames())
			.as("Update takes the same properties, and the required states")
			.containsExactlyElementsOf(Stream.concat(
					schema("InstructionTaskInput").path("properties").propertyNames().stream(),
					Stream.of("requiredStates")).toList())
			;
		// @formatter:on
	}

	@Test
	public void account_operations() {
		// THEN
		// @formatter:off
		then(ops.keySet())
			.as("All the account methods documented")
			.filteredOn(k -> k.matches("[A-Z]+ /user/account(/.*)?"))
			.containsExactlyInAnyOrder("POST /user/account", "GET /user/account/view",
					"POST /user/account/link", "POST /user/account/unlink",
					"POST /user/account/register")
			.allSatisfy(op -> then(ops.get(op).path("tags").valueStream().map(JsonNode::asString))
					.as("%s has the tag of both controllers", op)
					.containsExactly("account"))
			;
		for ( String op : List.of("POST /user/account", "POST /user/account/register") ) {
			then(ops.get(op).path("requestBody").path("content")
					.path(MediaType.APPLICATION_JSON_VALUE).path("schema").path("$ref").asString())
				.as("%s takes the details of an account", op)
				.isEqualTo("#/components/schemas/AccountInput")
				;
		}
		for ( String op : List.of("POST /user/account", "POST /user/account/register",
				"GET /user/account/view") ) {
			then(responseSchema(op))
				.as("%s gives an account", op)
				.isEqualTo("AccountInfoResult")
				;
		}
		then(schema("AccountInfo").path("properties").propertyNames())
			.as("Account properties, without the invoicing problem the web UI shows")
			.containsExactly("systemKey", "account", "entitlements", "parentAccount", "childAccounts")
			;
		then(schema("AccountDetailsInput").path("properties").path("currency").path("enum")
				.valueStream().map(JsonNode::asString))
			.as("Currency is the code of a supported currency, not an object")
			.containsExactly("NZD", "USD")
			;
		then(schema("AccountAddressInput").path("properties").propertyNames())
			.as("Address properties, without the street line properties of the web form")
			.containsExactly("name", "email", "street", "locality", "stateOrProvince", "region",
					"postalCode", "country", "timeZoneId")
			;
		then(schema("AccountAddressInput").path("required").valueStream().map(JsonNode::asString))
			.as("Required address properties")
			.containsExactlyInAnyOrder("name", "email", "street", "country", "timeZoneId")
			;

		final String link = "POST /user/account/link";
		then(parameterNames(link))
			.as("Credentials are not query parameters")
			.isEmpty()
			;
		then(ops.get(link).path("requestBody").path("content").propertyNames())
			.as("Credentials are posted as a form")
			.containsExactly(MediaType.APPLICATION_FORM_URLENCODED_VALUE)
			;
		then(schema("AccountLinkInput").path("properties").propertyNames())
			.as("Credential properties, without the verified account of the web form")
			.containsExactly("username", "password")
			;
		// @formatter:on
	}

	@Test
	public void billing_operations() {
		// GIVEN
		final String base = "GET /user/billing/";
		final List<String> kinds = List.of("invoices", "consolidated-invoices");

		// THEN
		// @formatter:off
		then(ops.keySet())
			.as("All the billing methods documented")
			.filteredOn(k -> k.matches("[A-Z]+ /user/billing(/.*)?"))
			.containsExactlyInAnyOrderElementsOf(Stream.concat(
				Stream.of("systemInfo", "costs"),
				kinds.stream().flatMap(kind -> Stream.of("list", "{invoiceId}", "{invoiceId}/render",
							"{invoiceId}/render/pdf", "preview", "preview/status", "preview/render",
							"preview/render/pdf")
						.map(path -> kind + "/" + path)))
				.map(path -> base + path).toList())
			.allSatisfy(op -> then(ops.get(op).path("tags").valueStream().map(JsonNode::asString))
					.as("%s has the tag of both controllers", op)
					.containsExactly("billing"))
			;
		for ( String op : List.of(base + "systemInfo", base + "costs") ) {
			then(ops.get(op).path("servers").valueStream().map(s -> s.path("url").asString()))
				.as("%s has the public path first", op)
				.containsExactly("/solaruser/api/v1/pub", "/solaruser/api/v1/sec")
				;
			then(parameterNames(op))
				.as("%s has the parameter of the public form", op)
				.containsExactly("key")
				;
		}
		then(responseSchema(base + "systemInfo"))
			.as("Gives a billing system")
			.isEqualTo("BillingSystemInfoResult")
			;
		then(responseSchema(base + "costs"))
			.as("Gives a list of prices")
			.isEqualTo("CostTiersListResult")
			;
		for ( String kind : kinds ) {
			final String path = base + kind + "/";
			then(responseSchema(path + "list"))
				.as("List of %s gives a page with totals", kind)
				.isEqualTo("InvoicePagedListResult")
				;
			for ( String op : List.of(path + "{invoiceId}", path + "preview") ) {
				then(responseSchema(op))
					.as("%s gives an invoice", op)
					.isEqualTo("InvoiceResult")
					;
			}
			for ( String op : List.of(path + "preview", path + "preview/status",
					path + "preview/render", path + "preview/render/pdf") ) {
				then(parameterNames(op))
					.as("%s has a month and the use of credit, but no user ID", op)
					.containsExactly("month", "useCredit")
					;
			}
			for ( String op : List.of(path + "{invoiceId}/render", path + "preview/render") ) {
				then(successResponse(ops.get(op)).path("content").propertyNames())
					.as("%s gives the types that can be rendered", op)
					.containsExactly(MediaType.TEXT_HTML_VALUE, MediaType.APPLICATION_PDF_VALUE)
					;
				then(successResponse(ops.get(op + "/pdf")).path("content").propertyNames())
					.as("%s/pdf gives a PDF", op)
					.containsExactly(MediaType.APPLICATION_PDF_VALUE)
					;
			}
		}
		then(parameterNames(base + "invoices/list"))
			.as("Invoice criteria, without the sort properties that are ignored")
			.containsExactly("unpaid", "includeConsolidated", "max", "offset")
			;
		then(parameterNames(base + "consolidated-invoices/list"))
			.as("Consolidated invoice criteria")
			.containsExactly("unpaid", "max", "offset")
			;
		then(responseSchema(base + "invoices/preview/status"))
			.as("Gives the state of a preview")
			.isEqualTo("InvoicePreviewStatusResult")
			;
		then(responseSchema(base + "consolidated-invoices/preview/status"))
			.as("Gives the state of the preview of each account")
			.isEqualTo("ConsolidatedInvoicePreviewStatusResult")
			;
		then(schema("Invoice").path("properties").propertyNames())
			.as("Invoice properties, without the lists that are repeated for the web UI")
			.contains("invoiceItems", "nodeUsageRecords", "localizedAccountInvoices",
					"localizedTaxInvoiceItemsGroupedByDescription")
			.doesNotContain("localizedInvoiceItems", "localizedNonTaxInvoiceItems",
					"localizedInvoiceUsageRecords")
			;
		// @formatter:on
	}

	@Test
	public void datumInsight_operations() {
		// GIVEN
		final String op = "GET /user/data-insight/overall";

		// THEN
		// @formatter:off
		then(responseSchema(op))
			.as("Gives statistics")
			.isEqualTo("DatumInsightStatisticsResult")
			;
		then(schema("DatumInsightDay").path("properties").propertyNames())
			.as("Daily count properties, without those that are never given")
			.doesNotContain("processed", "datumPostedCount", "datumMonthlyCount")
			.contains("ts", "nodeId", "sourceId", "datumPropertyPostedCount", "datumQueryCount")
			;
		then(schema("DatumInsightTotal").path("properties").propertyNames())
			.as("Stored count properties, without those of the activity of a day")
			.doesNotContain("processed", "datumPropertyPostedCount", "datumQueryCount")
			.contains("ts", "nodeId", "sourceId", "datumMonthlyCount")
			;
		// @formatter:on
	}

	@Test
	public void userEvent_operations() {
		// GIVEN
		final String op = "GET /user/events";

		// THEN
		// @formatter:off
		then(ops.keySet())
			.as("The user event method documented, without the deprecated node event hook methods")
			.filteredOn(k -> k.matches("[A-Z]+ /user/events?(/.*)?"))
			.containsExactly(op)
			;
		then(parameterNames(op))
			.as("List criteria exploded into the parameters that work")
			.containsExactly("startDate", "endDate", "tag", "tags", "searchFilter", "max", "offset")
			;
		then(ops.get(op).path("parameters").valueStream()
				.filter(p -> p.path("required").asBoolean(false)).map(p -> p.path("name").asString()))
			.as("Date range is required")
			.containsExactly("startDate", "endDate")
			;
		then(successResponse(ops.get(op)).path("content").propertyNames())
			.as("Gives JSON or CBOR, as other types are not supported or not readable")
			.containsExactly(MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_CBOR_VALUE)
			;
		then(responseSchema(op))
			.as("Gives a list of events")
			.isEqualTo("UserEventListResult")
			;
		then(schema("UserEventListResult").path("properties").path("data").path("items").path("$ref")
				.asString())
			.as("Data is a list of events")
			.isEqualTo("#/components/schemas/UserEvent")
			;
		then(schema("UserEvent").path("properties").propertyNames())
			.as("Event properties are those of the serialized form")
			.containsExactly("userId", "created", "eventId", "tags", "message", "data")
			;
		// @formatter:on
	}

	@Test
	public void userMetadata_operations() {
		// THEN
		// @formatter:off
		then(ops.keySet())
			.as("Methods for the token's own user documented, under one spelling of the path")
			.filteredOn(k -> k.contains("/user/meta") || k.contains("/users/meta"))
			.containsExactlyInAnyOrder("GET /users/meta", "POST /users/meta", "PUT /users/meta",
					"DELETE /users/meta")
			;
		then(ops.entrySet().stream().filter(e -> e.getKey().endsWith("/users/meta"))
				.map(e -> e.getValue().path("operationId").asString()).toList())
			.as("Operation IDs have no suffix for the other spelling")
			.containsExactlyInAnyOrder("userMetadataView", "userMetadataAdd", "userMetadataStore",
					"userMetadataDelete")
			;
		then(responseSchema("GET /users/meta"))
			.as("View gives the metadata")
			.isEqualTo("UserMetadataResult")
			;
		then(parameterNames("GET /users/meta"))
			.as("View takes no parameters")
			.isEmpty()
			;
		then(List.of(requestSchema("POST /users/meta"), requestSchema("PUT /users/meta")))
			.as("Add and store take general metadata")
			.containsOnly("GeneralMetadata")
			;
		then(List.of(responseSchema("POST /users/meta"), responseSchema("PUT /users/meta"),
				responseSchema("DELETE /users/meta")))
			.as("Writes give a result without data")
			.containsOnly("Result")
			;
		// @formatter:on
	}

	@Test
	public void node_associate() {
		// GIVEN
		JsonNode op = ops.get("POST /associate.{format}");

		// THEN
		// @formatter:off
		then(op)
			.as("Associate documented with a format path parameter")
			.isNotNull()
			;
		then(ops.keySet())
			.as("Associate documented once, and the certificate call left out")
			.filteredOn(k -> k.contains("associate") || k.contains("/cert."))
			.containsExactly("POST /associate.{format}")
			;
		then(op.path("servers").valueStream().map(s -> s.path("url").asString()).toList())
			.as("Associate served from the context path")
			.containsExactly("/solaruser")
			;
		then(op.has("security"))
			.as("Associate needs no token")
			.isFalse()
			;
		then(op.path("parameters").valueStream()
				.filter(p -> "format".equals(p.path("name").asString())).toList())
			.as("Format chooses JSON or XML")
			.singleElement()
			.satisfies(p -> {
				then(p.path("in").asString()).isEqualTo("path");
				then(p.path("schema").path("enum").valueStream().map(JsonNode::asString).toList())
					.containsExactly("json", "xml");
			})
			;
		then(formSchema("POST /associate.{format}"))
			.as("Associate takes a form")
			.isEqualTo("NodeAssociationParameters")
			;
		then(schema("NodeAssociationParameters").path("properties").propertyNames())
			.as("Associate form has only the invitation fields")
			.containsExactly("username", "confirmationKey", "keystorePassword")
			;
		then(successResponse(op).path("content").propertyNames())
			.as("Associate responds with JSON or XML")
			.containsExactly(MediaType.APPLICATION_JSON_VALUE, MediaType.TEXT_XML_VALUE)
			;
		then(responseSchema("POST /associate.{format}"))
			.as("Associate JSON response has a result property")
			.isEqualTo("NodeAssociationResult")
			;
		// @formatter:on
	}

	@Test
	public void secret_operations() {
		// THEN
		// @formatter:off
		then(parameterNames("GET /user/secrets/key-pair"))
			.as("Key pair list criteria exploded into the parameters that work")
			.containsExactly("key", "keys", "max", "offset")
			;
		then(parameterNames("GET /user/secrets/secret"))
			.as("Secret list criteria exploded into the parameters that work")
			.containsExactly("topic", "topics", "key", "keys", "max", "offset")
			;
		then(responseSchema("GET /user/secrets/key-pair"))
			.as("Key pair list gives a page of key pairs")
			.isEqualTo("UserKeyPairPagedListResult")
			;
		then(responseSchema("GET /user/secrets/secret"))
			.as("Secret list gives a page of secrets")
			.isEqualTo("UserSecretPagedListResult")
			;
		then(requestSchema("POST /user/secrets/key-pair"))
			.as("Key pair save takes a key pair input")
			.isEqualTo("UserKeyPairInput")
			;
		then(responseSchema("POST /user/secrets/key-pair"))
			.as("Key pair save gives the key pair")
			.isEqualTo("UserKeyPairResult")
			;
		then(requestSchema("POST /user/secrets/secret"))
			.as("Secret save takes a secret input")
			.isEqualTo("UserSecretInput")
			;
		then(responseSchema("POST /user/secrets/secret"))
			.as("Secret save gives the secret")
			.isEqualTo("UserSecretResult")
			;
		then(List.of(responseSchema("DELETE /user/secrets/key-pair"),
				responseSchema("DELETE /user/secrets/secret")))
			.as("Deletes give a result without data")
			.containsOnly("Result")
			;
		then(schema("UserSecretInput").path("properties").propertyNames())
			.as("Secret value given in one of three forms, not the raw bytes")
			.containsExactly("topic", "key", "secretValue", "secretBase64", "secretHex")
			;
		then(schema("UserSecretInput").path("required").valueStream().map(JsonNode::asString))
			.as("Secret value forms are not each required")
			.containsExactlyInAnyOrder("key", "topic")
			;
		then(schema("UserKeyPair").path("properties").propertyNames())
			.as("Key pair has no key data")
			.containsExactly("userId", "key", "created", "modified")
			;
		then(schema("UserSecret").path("properties").propertyNames())
			.as("Secret has no value")
			.containsExactly("userId", "topic", "key", "created", "modified")
			;
		// @formatter:on
	}

	@Test
	public void flux_operations() {
		// GIVEN
		JsonNode create = ops.get("POST /user/flux/agg/pub/settings").path("responses");

		// THEN
		// @formatter:off
		then(create.propertyNames())
			.as("Create has no 200 response")
			.doesNotContain("200")
			.as("Create has a 201 response")
			.contains("201")
			;
		then(create.path("201").path("headers").path("Location").path("schema").path("type")
				.asString(""))
			.as("Create gives the new settings' path in a Location header")
			.isEqualTo("string")
			;
		then(responseSchema("POST /user/flux/agg/pub/settings"))
			.as("Create gives the settings")
			.isEqualTo("FluxAggregatePublishSettingsResult")
			;
		then(List.of(responseSchema("GET /user/flux/agg/pub/settings/{configurationId}"),
				responseSchema("PUT /user/flux/agg/pub/settings/{configurationId}")))
			.as("View and update give the settings")
			.containsOnly("FluxAggregatePublishSettingsResult")
			;
		then(List.of(responseSchema("GET /user/flux/agg/pub/default-settings"),
				responseSchema("PUT /user/flux/agg/pub/default-settings")))
			.as("Default view and save give the default settings")
			.containsOnly("FluxDefaultAggregatePublishSettingsResult")
			;
		then(List.of(responseSchema("DELETE /user/flux/agg/pub/default-settings"),
				responseSchema("DELETE /user/flux/agg/pub/settings/{configurationId}")))
			.as("Deletes give a result without data")
			.containsOnly("Result")
			;
		then(responseSchema("GET /user/flux/agg/pub/settings"))
			.as("List gives a page of settings")
			.isEqualTo("FluxAggregatePublishSettingsPagedListResult")
			;
		then(parameterNames("GET /user/flux/agg/pub/settings"))
			.as("List criteria exploded into the parameters that work")
			.containsExactly("nodeId", "nodeIds", "sourceId", "sourceIds", "max", "offset")
			;
		then(List.of(requestSchema("POST /user/flux/agg/pub/settings"),
				requestSchema("PUT /user/flux/agg/pub/settings/{configurationId}")))
			.as("Create and update take a settings input")
			.containsOnly("FluxAggregatePublishSettingsInput")
			;
		then(schema("FluxAggregatePublishSettingsInput").path("properties").propertyNames())
			.as("Settings input without the form's delimited forms")
			.containsExactly("nodeIds", "sourceIds", "publish", "retain")
			;
		then(requestSchema("PUT /user/flux/agg/pub/default-settings"))
			.as("Default save takes a default settings input")
			.isEqualTo("FluxDefaultAggregatePublishSettingsInput")
			;
		// @formatter:on
	}

	@Test
	public void datumExpire_operations() {
		// THEN
		// @formatter:off
		then(responseSchema("GET /user/expire/services/aggregation"))
			.as("Aggregation types are localized service infos")
			.isEqualTo("LocalizedServiceInfoListResult")
			;
		then(responseSchema("GET /user/expire/configs"))
			.as("List gives the policies object")
			.isEqualTo("DatumExpirePoliciesResult")
			;
		then(requestSchema("POST /user/expire/configs/data"))
			.as("Save takes a policy input")
			.isEqualTo("DatumExpirePolicyInput")
			;
		then(responseSchema("POST /user/expire/configs/data"))
			.as("Save gives the policy")
			.isEqualTo("DatumExpirePolicyResult")
			;
		then(responseSchema("DELETE /user/expire/configs/data/{id}"))
			.as("Delete gives a result without data")
			.isEqualTo("Result")
			;
		then(responseSchema("GET /user/expire/configs/data/{id}/preview"))
			.as("Preview gives counts")
			.isEqualTo("DatumRecordCountsResult")
			;
		then(schema("DatumExpirePolicyInput").path("properties").propertyNames())
			.as("Policy input without the service properties, which nothing uses")
			.containsExactly("id", "name", "serviceIdentifier", "active", "expireDays", "datumFilter")
			;
		then(schema("DatumExpirePolicyInput").path("required").valueStream().map(JsonNode::asString))
			.as("Policy input required properties")
			.containsExactlyInAnyOrder("name", "serviceIdentifier")
			;
		then(schema("DatumExpirePolicyInput").path("properties").path("expireDays").path("minimum").asInt())
			.as("Policy input has the lower limit of the expire days")
			.isEqualTo(1)
			;
		then(schema("DatumExpirePolicyInput").path("properties").path("expireDays").path("maximum").asInt())
			.as("Policy input has the upper limit of the expire days")
			.isEqualTo(36_500)
			;
		then(schema("DatumExpireFilterInput").path("properties").propertyNames())
			.as("Policy filter has only the criteria a policy uses")
			.containsExactlyInAnyOrder("aggregationKey", "nodeIds", "sourceIds")
			;
		then(schema("DatumExpirePolicy").path("properties").propertyNames())
			.as("Policy without the stored form of its filter")
			.containsExactly("id", "created", "userId", "name", "serviceIdentifier", "active",
					"expireDays", "datumFilter", "tokenId")
			;
		// @formatter:on
	}

	@Test
	public void datumDelete_operations() {
		// GIVEN
		JsonNode idsBody = ops.get("POST /user/expire/datum-delete/ids").path("requestBody")
				.path("content").path(MediaType.APPLICATION_JSON_VALUE).path("schema");

		// THEN
		// @formatter:off
		then(List.of(formSchema("POST /user/expire/datum-delete"),
				formSchema("POST /user/expire/datum-delete/confirm")))
			.as("Preview and delete take the same form")
			.containsOnly("DatumDeleteParameters")
			;
		then(schema("DatumDeleteParameters").path("properties").propertyNames())
			.as("Delete form has only the criteria a delete uses")
			.containsExactly("nodeId", "nodeIds", "sourceId", "sourceIds", "localStartDate",
					"localEndDate")
			;
		then(schema("DatumDeleteParameters").path("required").valueStream().map(JsonNode::asString))
			.as("Delete date range is required")
			.containsExactlyInAnyOrder("localStartDate", "localEndDate")
			;
		then(examples(ops.get("POST /user/expire/datum-delete/confirm").path("requestBody").path("content")
				.path(MediaType.APPLICATION_FORM_URLENCODED_VALUE)))
			.as("Delete has no example: tools can leave out its optional fields, and so match all nodes")
			.isEmpty()
			;
		then(List.of("localStartDate", "localEndDate"))
			.as("Delete dates have no example, so an unedited request is refused")
			.allSatisfy(n -> then(schema("DatumDeleteParameters").path("properties").path(n)
					.has("example")).isFalse())
			;
		then(responseSchema("POST /user/expire/datum-delete"))
			.as("Preview gives counts")
			.isEqualTo("DatumRecordCountsResult")
			;
		then(List.of(responseSchema("POST /user/expire/datum-delete/confirm"),
				responseSchema("GET /user/expire/datum-delete/jobs/{id}")))
			.as("Delete and job view give a job")
			.containsOnly("DatumDeleteJobResult")
			;
		then(parameterNames("GET /user/expire/datum-delete/jobs"))
			.as("Job list criteria")
			.containsExactly("states")
			;
		then(responseSchema("GET /user/expire/datum-delete/jobs"))
			.as("Job list gives jobs")
			.isEqualTo("DatumDeleteJobListResult")
			;
		then(idsBody.path("maxItems").asInt())
			.as("Delete by ID takes a limited number of identifiers")
			.isEqualTo(100)
			;
		then(schema("DatumIdInput").path("properties").propertyNames())
			.as("Only node datum can be deleted, so the kind is not an input")
			.containsExactly("objectId", "sourceId", "streamId", "timestamp")
			;
		then(responseSchema("POST /user/expire/datum-delete/ids"))
			.as("Delete by ID gives the deleted identifiers")
			.isEqualTo("DatumIdListResult")
			;
		// @formatter:on
	}

	@Test
	public void datumExport_operations() {
		// THEN
		// @formatter:off
		then(List.of(responseSchema("GET /user/export/services/output"),
				responseSchema("GET /user/export/services/destination")))
			.as("Output formats and destinations are services with settings")
			.containsOnly("ConfigurableServiceInfoListResult")
			;
		then(List.of(responseSchema("GET /user/export/services/compression"),
				responseSchema("GET /user/export/services/schedule"),
				responseSchema("GET /user/export/services/aggregation")))
			.as("Compression, schedule and aggregation types are localized service infos")
			.containsOnly("LocalizedServiceInfoListResult")
			;
		then(responseSchema("GET /user/export/configs"))
			.as("List gives the configurations object")
			.isEqualTo("DatumExportConfigurationsResult")
			;
		then(List.of("datumExportConfigs:DatumExportConfiguration", "dataConfigs:DatumExportDataConfiguration",
				"destinationConfigs:DatumExportDestinationConfiguration",
				"outputConfigs:DatumExportOutputConfiguration"))
			.as("Configurations object has a list of each kind")
			.allSatisfy(e -> {
				String[] c = e.split(":");
				then(schema("DatumExportConfigurations").path("properties").path(c[0]).path("items")
						.path("$ref").asString()).endsWith("/" + c[1]);
			})
			;
		then(List.of(responseSchema("POST /user/export/configs"),
				responseSchema("POST /user/export/configs/{configId}")))
			.as("Create and update give the export configuration")
			.containsOnly("DatumExportConfigurationResult")
			;
		then(List.of(requestSchema("POST /user/export/configs"),
				requestSchema("POST /user/export/configs/{configId}")))
			.as("Create and update take the same input")
			.containsOnly("DatumExportConfigurationInput")
			;
		then(List.of(requestSchema("POST /user/export/configs/data"),
				responseSchema("POST /user/export/configs/data")))
			.as("Data configuration save")
			.containsExactly("DatumExportDataConfigurationInput", "DatumExportDataConfigurationResult")
			;
		then(List.of(requestSchema("POST /user/export/configs/output"),
				responseSchema("POST /user/export/configs/output")))
			.as("Output configuration save")
			.containsExactly("DatumExportOutputConfigurationInput",
					"DatumExportOutputConfigurationResult")
			;
		then(List.of(requestSchema("POST /user/export/configs/destination"),
				responseSchema("POST /user/export/configs/destination")))
			.as("Destination configuration save")
			.containsExactly("DatumExportDestinationConfigurationInput",
					"DatumExportDestinationConfigurationResult")
			;
		then(List.of("/{configId}", "/data/{id}", "/output/{id}", "/destination/{id}"))
			.as("Deletes give a result without data")
			.allSatisfy(p -> then(responseSchema("DELETE /user/export/configs" + p)).isEqualTo("Result"))
			;
		then(requestSchema("POST /user/export/configs/{configId}/date"))
			.as("Date change takes a date")
			.isEqualTo("DatumExportDateInput")
			;
		then(schema(responseSchema("POST /user/export/configs/{configId}/date")).path("properties")
				.path("data").has("format"))
			.as("Changed date is a local date, not an RFC 3339 one")
			.isFalse()
			;
		// @formatter:on
	}

	@Test
	public void datumExport_configurationSchemas() {
		// THEN
		// @formatter:off
		then(schema("DatumExportConfigurationInput").path("properties").propertyNames())
			.as("Export input refers to its configurations, and leaves out what has no effect")
			.containsExactly("id", "name", "scheduleKey", "minimumExportDate", "dataConfigurationId",
					"outputConfigurationId", "destinationConfigurationId")
			;
		then(schema("DatumExportConfigurationInput").path("required").valueStream().map(JsonNode::asString))
			.as("Export input required properties")
			.containsExactlyInAnyOrder("name", "scheduleKey")
			;
		then(schema("DatumExportOutputConfigurationInput").path("required").valueStream()
				.map(JsonNode::asString))
			.as("Output input required properties")
			.containsExactlyInAnyOrder("name", "serviceIdentifier", "compressionTypeKey")
			;
		then(List.of("DatumExportDataConfigurationInput", "DatumExportDestinationConfigurationInput"))
			.as("Data and destination input required properties")
			.allSatisfy(n -> then(schema(n).path("required").valueStream().map(JsonNode::asString))
					.containsExactlyInAnyOrder("name", "serviceIdentifier"))
			;
		then(List.of("DatumExportConfigurationInput", "DatumExportDataConfigurationInput",
				"DatumExportOutputConfigurationInput", "DatumExportDestinationConfigurationInput"))
			.as("Name has the length limit of the validation")
			.allSatisfy(n -> then(schema(n).path("properties").path("name").path("maxLength").asInt())
					.isEqualTo(64))
			;
		then(List.of("DatumExportDataConfigurationInput", "DatumExportOutputConfigurationInput",
				"DatumExportDestinationConfigurationInput"))
			.as("Service identifier has the length limit of the validation")
			.allSatisfy(n -> then(schema(n).path("properties").path("serviceIdentifier").path("maxLength")
					.asInt()).isEqualTo(128))
			;
		then(List.of("DatumExportConfiguration", "DatumExportDataConfiguration",
				"DatumExportOutputConfiguration", "DatumExportDestinationConfiguration"))
			.as("Every configuration has the token it was last saved with")
			.allSatisfy(n -> then(schema(n).path("properties").propertyNames()).contains("tokenId"))
			;
		then(schema("DatumExportFilterInput").path("properties").propertyNames())
			.as("Data filter has no dates, which the schedule chooses")
			.containsExactly("nodeId", "nodeIds", "sourceId", "sourceIds", "aggregation",
					"aggregationKey", "readingType")
			;
		// @formatter:on
	}

	@Test
	public void datumExport_tasks() {
		// THEN
		// @formatter:off
		then(List.of(requestSchema("POST /user/export/adhoc"),
				requestSchema("POST /user/export/adhocRef")))
			.as("Each submit has its own input")
			.containsExactly("DatumExportAdhocInput", "DatumExportAdhocReferenceInput")
			;
		then(schema("DatumExportAdhocInput").path("properties").propertyNames())
			.as("Ad hoc input has its own output and destination")
			.containsExactly("name", "dataConfiguration", "outputConfiguration",
					"destinationConfiguration")
			;
		then(schema("DatumExportAdhocReferenceInput").path("properties").propertyNames())
			.as("Ad hoc reference input refers to an output and destination")
			.containsExactly("name", "dataConfiguration", "outputConfigurationId",
					"destinationConfigurationId")
			;
		then(schema("DatumExportAdhocFilterInput").path("properties").propertyNames())
			.as("Ad hoc filter has dates")
			.contains("nodeIds", "sourceIds", "startDate", "endDate", "localStartDate", "localEndDate")
			;
		then(List.of(responseSchema("POST /user/export/adhoc"),
				responseSchema("POST /user/export/adhocRef")))
			.as("Submits give a task")
			.containsOnly("DatumExportTaskResult")
			;
		then(responseSchema("GET /user/export/adhoc"))
			.as("List gives tasks")
			.isEqualTo("DatumExportTaskListResult")
			;
		then(parameterNames("GET /user/export/adhoc"))
			.as("Task list criteria")
			.containsExactly("states", "success")
			;
		// @formatter:on
	}

	@Test
	public void datumImport_operations() {
		// THEN
		// @formatter:off
		then(responseSchema("GET /user/import/services/input"))
			.as("Input formats are services with settings")
			.isEqualTo("ConfigurableServiceInfoListResult")
			;
		then(responseSchema("POST /user/import/jobs"))
			.as("Submit gives a receipt")
			.isEqualTo("DatumImportReceiptResult")
			;
		then(responseSchema("GET /user/import/jobs"))
			.as("List gives jobs")
			.isEqualTo("DatumImportJobListResult")
			;
		then(List.of("GET /user/import/jobs/{jobId}", "POST /user/import/jobs/{jobId}",
				"DELETE /user/import/jobs/{jobId}", "POST /user/import/jobs/{jobId}/confirm"))
			.as("View, update, delete and confirm give the job")
			.allSatisfy(op -> then(responseSchema(op)).isEqualTo("DatumImportJobResult"))
			;
		then(responseSchema("GET /user/import/jobs/{jobId}/preview"))
			.as("Preview gives a page of datum")
			.isEqualTo("DatumImportPreviewDatumPagedListResult")
			;
		then(requestSchema("POST /user/import/jobs/{jobId}"))
			.as("Update takes a configuration")
			.isEqualTo("DatumImportConfigurationInput")
			;
		then(parameterNames("GET /user/import/jobs"))
			.as("List criteria")
			.containsExactly("states")
			;
		then(parameterNames("GET /user/import/jobs/{jobId}/preview"))
			.as("Preview parameters")
			.containsExactly("jobId", "count")
			;
		then(parameterNames("DELETE /user/import/jobs/{jobId}"))
			.as("Delete parameters")
			.containsExactly("jobId", "force")
			;
		// @formatter:on
	}

	@Test
	public void datumImport_submit() {
		// GIVEN
		JsonNode content = ops.get("POST /user/import/jobs").path("requestBody").path("content");
		JsonNode body = content.path(MediaType.MULTIPART_FORM_DATA_VALUE);

		// THEN
		// @formatter:off
		then(content.propertyNames())
			.as("Only multipart content is accepted")
			.containsExactly(MediaType.MULTIPART_FORM_DATA_VALUE)
			;
		then(body.path("schema").path("$ref").asString())
			.as("Parts have a schema")
			.endsWith("/DatumImportSubmitInput")
			;
		then(schema("DatumImportSubmitInput").path("required").valueStream().map(JsonNode::asString))
			.as("Both parts are required")
			.containsExactlyInAnyOrder("config", "data")
			;
		then(schema("DatumImportSubmitInput").path("properties").path("config").path("$ref").asString())
			.as("Configuration part has the schema of an update")
			.endsWith("/DatumImportConfigurationInput")
			;
		thenObject(schema("DatumImportSubmitInput").path("properties").path("data"))
			.as("Data part is a file")
			.returns("string", n -> n.path("type").asString())
			.returns("binary", n -> n.path("format").asString())
			;
		then(body.path("encoding").path("config").path("contentType").asString())
			.as("Configuration part is JSON, or it is refused")
			.isEqualTo(MediaType.APPLICATION_JSON_VALUE)
			;
		then(body.path("examples").valueStream().map(e -> e.path("value")))
			.as("Has examples")
			.isNotEmpty()
			.allSatisfy(e -> {
				thenObject(e.path("data").asString())
					.as("Data is given as a file, in the form cURL uses, or it is refused")
					.asString().startsWith("@")
					;
				then(schema("DatumImportConfigurationInput").path("properties").propertyNames())
					.as("Configuration has documented properties only")
					.containsAll(e.path("config").propertyNames())
					;
				then(schema("DatumImportFormatConfigurationInput").path("properties").propertyNames())
					.as("Input configuration has documented properties only")
					.containsAll(e.path("config").path("inputConfiguration").propertyNames())
					;
			})
			;
		// @formatter:on
	}

	@Test
	public void config_public() {
		// GIVEN
		JsonNode op = ops.get("GET /config");

		// THEN
		// @formatter:off
		then(op.path("servers").valueStream().map(s -> s.path("url").asString()).toList())
			.as("Public path listed first")
			.containsExactly("/solaruser/api/v1/pub", "/solaruser/api/v1/sec")
			;
		then(op.path("security").valueStream().anyMatch(JsonNode::isEmpty))
			.as("Token optional")
			.isTrue()
			;
		// @formatter:on
	}

}
