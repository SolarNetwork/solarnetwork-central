/* ==================================================================
 * SwaggerUtilsTests.java - 8/11/2026 8:50:43 am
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

import static net.solarnetwork.central.web.SwaggerUtils.TOKEN_SECURITY_HTTP_SCHEME;
import static net.solarnetwork.central.web.SwaggerUtils.TOKEN_SECURITY_SCHEME_NAME;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.SpecVersion;
import io.swagger.v3.oas.models.media.ArraySchema;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MapSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.tags.Tag;
import net.solarnetwork.central.web.SwaggerUtils;

/**
 * Test cases for the {@link SwaggerUtils} class.
 *
 * @author matt
 * @version 1.1
 */
public class SwaggerUtilsTests {

	private static Entry<String, PathItem> path(String path) {
		return Map.entry(path, new PathItem());
	}

	private static Tag tag(String name) {
		return new Tag().name(name);
	}

	@Test
	public void pathsSorter_rootFirst() {
		// GIVEN
		List<Entry<String, PathItem>> paths = List.of(path("/b"), path("/"), path("/a"));

		// WHEN
		List<String> result = paths.stream().sorted(new SwaggerUtils.PathsSorter()).map(Entry::getKey)
				.toList();

		// THEN
		// @formatter:off
		then(result)
			.as("Root path sorted before all other paths")
			.containsExactly("/", "/a", "/b")
			;
		// @formatter:on
	}

	@Test
	public void pathsSorter_equal() {
		// GIVEN
		Entry<String, PathItem> a = path("/a/b");
		Entry<String, PathItem> b = path("/a/b");

		// WHEN
		var sorter = new SwaggerUtils.PathsSorter();
		int ab = sorter.compare(a, b);
		int ba = sorter.compare(b, a);

		// THEN
		then(ab).as("Equal paths compare as equal").isZero();
		then(ba).as("Equal paths compare as equal when reversed").isZero();
	}

	@Test
	public void apiTagSorter_delimiterOnlyFirst() {
		// GIVEN
		List<Tag> tags = List.of(tag("b"), tag("-"), tag("a"));

		// WHEN
		List<String> result = tags.stream().sorted(new SwaggerUtils.ApiTagSorter()).map(Tag::getName)
				.toList();

		// THEN
		// @formatter:off
		then(result)
			.as("Delimiter-only name sorted before all other names")
			.containsExactly("-", "a", "b")
			;
		// @formatter:on
	}

	@Test
	public void apiTagSorter_equal() {
		// GIVEN
		Tag a = tag("a");
		Tag b = tag("a");

		// WHEN
		var sorter = new SwaggerUtils.ApiTagSorter();
		int ab = sorter.compare(a, b);
		int ba = sorter.compare(b, a);

		// THEN
		then(ab).as("Equal names compare as equal").isZero();
		then(ba).as("Equal names compare as equal when reversed").isZero();
	}

	@ParameterizedTest
	@CsvSource({ "/api/v1/sec/nodes, true", "/api/v1/sec, true", "sec/nodes, true",
			"/api/v1/pub/nodes, false", "/api/v1/secure/nodes, false", "/api/v1/nodes/sec-ret, false",
			"/, false", })
	public void isSecurePath(String path, boolean expected) {
		// WHEN
		boolean result = SwaggerUtils.isSecurePath(path);

		// THEN
		then(result).as("Path [%s] is secure only with a 'sec' path segment", path).isEqualTo(expected);
	}

	private static SecurityRequirement tokenRequirement() {
		return new SecurityRequirement().addList(TOKEN_SECURITY_SCHEME_NAME);
	}

	@Test
	public void addTokenSecurity() {
		// GIVEN
		// @formatter:off
		OpenAPI api = new OpenAPI().paths(new Paths()
				.addPathItem("/api/v1/sec/nodes", new PathItem()
						.get(new Operation())
						.post(new Operation()))
				.addPathItem("/api/v1/pub/nodes", new PathItem()
						.get(new Operation()))
				.addPathItem("/api/v1/secure/nodes", new PathItem()
						.get(new Operation())));
		// @formatter:on

		// WHEN
		SwaggerUtils.addTokenSecurity(api);

		// THEN
		// @formatter:off
		then(api.getComponents().getSecuritySchemes())
			.as("Token security scheme declared")
			.containsOnlyKeys(TOKEN_SECURITY_SCHEME_NAME)
			.extractingByKey(TOKEN_SECURITY_SCHEME_NAME)
			.as("Scheme is HTTP authentication")
			.returns(SecurityScheme.Type.HTTP, from(SecurityScheme::getType))
			.as("HTTP authentication scheme is SNWS2")
			.returns(TOKEN_SECURITY_HTTP_SCHEME, from(SecurityScheme::getScheme))
			.as("Description given")
			.doesNotReturn(null, from(SecurityScheme::getDescription))
			;
		then(api.getPaths().get("/api/v1/sec/nodes").readOperations())
			.as("Every operation of a secure path requires the token")
			.hasSize(2)
			.allSatisfy(op -> {
				then(op.getSecurity())
					.as("Token is the only security requirement")
					.containsExactly(tokenRequirement())
					;
			})
			;
		then(api.getPaths().get("/api/v1/pub/nodes").getGet().getSecurity())
			.as("Public path has no security requirement")
			.isNull()
			;
		then(api.getPaths().get("/api/v1/secure/nodes").getGet().getSecurity())
			.as("Path without a 'sec' segment has no security requirement")
			.isNull()
			;
		// @formatter:on
	}

	@Test
	public void addTokenSecurity_appliedTwice() {
		// GIVEN
		OpenAPI api = new OpenAPI().paths(
				new Paths().addPathItem("/api/v1/sec/nodes", new PathItem().get(new Operation())));

		// WHEN
		SwaggerUtils.addTokenSecurity(api);
		SwaggerUtils.addTokenSecurity(api);

		// THEN
		// @formatter:off
		then(api.getComponents().getSecuritySchemes())
			.as("Token security scheme declared once")
			.containsOnlyKeys(TOKEN_SECURITY_SCHEME_NAME)
			;
		then(api.getPaths().get("/api/v1/sec/nodes").getGet().getSecurity())
			.as("Token security requirement added once")
			.containsExactly(tokenRequirement())
			;
		// @formatter:on
	}

	@Test
	public void addTokenSecurity_otherRequirement() {
		// GIVEN
		SecurityRequirement other = new SecurityRequirement().addList("other");
		OpenAPI api = new OpenAPI().paths(new Paths().addPathItem("/api/v1/sec/nodes",
				new PathItem().get(new Operation().addSecurityItem(other))));

		// WHEN
		SwaggerUtils.addTokenSecurity(api);

		// THEN
		// @formatter:off
		then(api.getPaths().get("/api/v1/sec/nodes").getGet().getSecurity())
			.as("Token security requirement added as an alternative to the existing one")
			.containsExactly(other, tokenRequirement())
			;
		// @formatter:on
	}

	@Test
	public void addTokenSecurity_noPaths() {
		// GIVEN
		OpenAPI api = new OpenAPI();

		// WHEN
		SwaggerUtils.addTokenSecurity(api);

		// THEN
		// @formatter:off
		then(api.getComponents().getSecuritySchemes())
			.as("Token security scheme declared without any paths")
			.containsOnlyKeys(TOKEN_SECURITY_SCHEME_NAME)
			;
		// @formatter:on
	}

	@Test
	public void removeTrailingSlashPaths() {
		// GIVEN
		// @formatter:off
		OpenAPI api = new OpenAPI().paths(new Paths()
				.addPathItem("/", new PathItem().get(new Operation()))
				.addPathItem("/a", new PathItem().get(new Operation()))
				.addPathItem("/a/", new PathItem().get(new Operation()))
				.addPathItem("/b/", new PathItem().get(new Operation())));
		// @formatter:on

		// WHEN
		SwaggerUtils.removeTrailingSlashPaths(api);

		// THEN
		// @formatter:off
		then(api.getPaths())
			.as("Trailing slash copy of another path removed; root and paths without a copy kept")
			.containsOnlyKeys("/", "/a", "/b/")
			;
		// @formatter:on
	}

	@Test
	public void removeTrailingSlashPaths_noPaths() {
		// GIVEN
		OpenAPI api = new OpenAPI();

		// WHEN
		SwaggerUtils.removeTrailingSlashPaths(api);

		// THEN
		then(api.getPaths()).as("No paths added").isNull();
	}

	private static Parameter param(String in, String name) {
		return new Parameter().in(in).name(name).schema(new StringSchema());
	}

	@Test
	public void removeIgnoredHeaderParameters() {
		// GIVEN
		Parameter date = param("header", "X-SN-Date");
		Parameter queryAccept = param("query", "accept");
		// @formatter:off
		OpenAPI api = new OpenAPI().paths(new Paths()
				.addPathItem("/a", new PathItem()
						.parameters(new ArrayList<>(List.of(param("header", "Authorization"))))
						.get(new Operation().parameters(new ArrayList<>(List.of(
								param("header", "Accept"),
								param("header", "accept-encoding"),
								param("header", "Content-Type"),
								date,
								queryAccept))))));
		// @formatter:on

		// WHEN
		SwaggerUtils.removeIgnoredHeaderParameters(api);

		// THEN
		PathItem path = api.getPaths().get("/a");
		// @formatter:off
		then(path.getParameters())
			.as("Path parameters removed, leaving none")
			.isNull()
			;
		then(path.getGet().getParameters())
			.as("Ignored headers removed case-insensitively; other headers and query parameters kept")
			.containsExactly(date, queryAccept)
			;
		// @formatter:on
	}

	@Test
	public void replaceWildcardResponseMediaTypes() {
		// GIVEN
		Schema<?> ok = new Schema<>().$ref("#/components/schemas/Ok");
		Schema<?> err = new Schema<>().$ref("#/components/schemas/Err");
		MediaType json = new MediaType().schema(new StringSchema());
		// @formatter:off
		OpenAPI api = new OpenAPI().paths(new Paths()
				.addPathItem("/a", new PathItem()
						.get(new Operation().responses(new ApiResponses()
								.addApiResponse("200", new ApiResponse().content(new Content()
										.addMediaType("*/*", new MediaType().schema(ok).example("ex"))))
								.addApiResponse("400", new ApiResponse().content(new Content()
										.addMediaType("application/json", json)
										.addMediaType("*/*", new MediaType().schema(err))))
								.addApiResponse("204", new ApiResponse())))));
		// @formatter:on

		// WHEN
		SwaggerUtils.replaceWildcardResponseMediaTypes(api, List.of("application/json", "text/csv"));

		// THEN
		ApiResponses responses = api.getPaths().get("/a").getGet().getResponses();
		// @formatter:off
		then(responses.get("200").getContent())
			.as("Wildcard replaced by the given media types, in order")
			.containsOnlyKeys("application/json", "text/csv")
			.allSatisfy((type, mt) -> {
				then(mt)
					.as("%s has the wildcard schema", type)
					.returns(ok, from(MediaType::getSchema))
					.as("%s has the wildcard example", type)
					.returns("ex", from(MediaType::getExample))
					;
			})
			;
		then(responses.get("400").getContent())
			.as("Declared media type kept; wildcard replaced by the media types not declared")
			.containsOnlyKeys("application/json", "text/csv")
			.as("Declared media type unchanged")
			.containsEntry("application/json", json)
			;
		then(responses.get("400").getContent().get("text/csv"))
			.as("Added media type has the wildcard schema")
			.returns(err, from(MediaType::getSchema))
			.as("No example when the wildcard has none")
			.returns(false, from(MediaType::getExampleSetFlag))
			;
		then(responses.get("204").getContent())
			.as("Response without content unchanged")
			.isNull()
			;
		// @formatter:on
	}

	private static List<String> names(List<Parameter> params) {
		return params.stream().map(Parameter::getName).toList();
	}

	@SuppressWarnings("rawtypes")
	private static OpenAPI explodeApi(Parameter criteria, Map<String, Schema> schemas) {
		// @formatter:off
		Components components = new Components();
		schemas.forEach(components::addSchemas);
		return new OpenAPI(SpecVersion.V31)
				.components(components)
				.paths(new Paths().addPathItem("/a", new PathItem().get(new Operation()
						.parameters(new ArrayList<>(List.of(criteria, param("query", "readingType"))))
						.responses(new ApiResponses().addApiResponse("200", new ApiResponse()
								.content(new Content().addMediaType("*/*", new MediaType()
										.schema(new Schema<>().$ref("#/components/schemas/Result"))))))
						)));
		// @formatter:on
	}

	@Test
	@SuppressWarnings("rawtypes")
	public void explodeObjectQueryParameters() {
		// GIVEN
		// @formatter:off
		Schema<?> filter = new ObjectSchema()
				.addProperty("nodeId", new IntegerSchema().format("int64").description("The node."))
				.addProperty("nodeIds", new ArraySchema().items(new IntegerSchema())
						.description("The nodes."))
				.addProperty("location", new Schema<>().$ref("#/components/schemas/Location"))
				.addProperty("filter", new MapSchema())
				.addProperty("sorts", new ArraySchema()
						.items(new Schema<>().$ref("#/components/schemas/Sort")))
				.addProperty("readingType", new StringSchema().description("Ignored."))
				.addProperty("old", new StringSchema().deprecated(true))
				.addRequiredItem("nodeId");
		Map<String, Schema> schemas = Map.of(
				"Filter", filter,
				"Location", new ObjectSchema()
						.addProperty("country", new StringSchema().description("The country.")),
				"Sort", new ObjectSchema().addProperty("sortKey", new StringSchema()),
				"Result", new ObjectSchema().addProperty("value", new StringSchema()));
		Parameter criteria = new Parameter().in("query").name("criteria").required(true)
				.style(Parameter.StyleEnum.FORM).explode(true)
				.schema(new Schema<>().$ref("#/components/schemas/Filter"));
		// @formatter:on
		OpenAPI api = explodeApi(criteria, schemas);
		Parameter readingType = api.getPaths().get("/a").getGet().getParameters().get(1);

		// WHEN
		SwaggerUtils.explodeObjectQueryParameters(api);

		// THEN
		List<Parameter> params = api.getPaths().get("/a").getGet().getParameters();
		// @formatter:off
		then(names(params))
			.as("Object parameter replaced by its simple and nested properties, in order; "
					+ "maps and object arrays left out; explicit parameter wins a name clash")
			.containsExactly("nodeId", "nodeIds", "location.country", "old", "readingType")
			;
		then(params)
			.as("Every exploded parameter is a query parameter")
			.allSatisfy(p -> then(p.getIn()).isEqualTo("query"))
			.element(0)
			.as("Property description moved to the parameter")
			.returns("The node.", from(Parameter::getDescription))
			.as("Required property is a required parameter")
			.returns(true, from(Parameter::getRequired))
			.extracting(Parameter::getSchema)
			.as("Parameter schema keeps the property type")
			.returns("int64", from(Schema::getFormat))
			.as("Parameter schema has no description of its own")
			.returns(null, from(Schema::getDescription))
			;
		then(params.get(1))
			.as("Optional property is not required")
			.returns(null, from(Parameter::getRequired))
			.as("Array property is exploded into repeated parameters")
			.returns(Parameter.StyleEnum.FORM, from(Parameter::getStyle))
			.returns(true, from(Parameter::getExplode))
			;
		then(params.get(2))
			.as("Nested property description moved to the parameter")
			.returns("The country.", from(Parameter::getDescription))
			;
		then(params.get(3))
			.as("Deprecated property is a deprecated parameter")
			.returns(true, from(Parameter::getDeprecated))
			;
		then(params.get(4))
			.as("Explicit parameter kept as it was")
			.isSameAs(readingType)
			;
		then(api.getComponents().getSchemas())
			.as("Exploded schemas, and schemas only they refer to, removed")
			.containsOnlyKeys("Result")
			;
		then(filter.getProperties().get("nodeId").getDescription())
			.as("Component property not changed")
			.isEqualTo("The node.")
			;
		// @formatter:on
	}

	@Test
	@SuppressWarnings("rawtypes")
	public void explodeObjectQueryParameters_schemaStillReferenced() {
		// GIVEN
		// @formatter:off
		Map<String, Schema> schemas = Map.of(
				"Filter", new ObjectSchema()
						.addProperty("location", new Schema<>().$ref("#/components/schemas/Location")),
				"Location", new ObjectSchema().addProperty("country", new StringSchema()),
				"Result", new ObjectSchema()
						.addProperty("location", new Schema<>().$ref("#/components/schemas/Location")));
		Parameter criteria = new Parameter().in("query").name("criteria")
				.schema(new Schema<>().$ref("#/components/schemas/Filter"));
		// @formatter:on
		OpenAPI api = explodeApi(criteria, schemas);

		// WHEN
		SwaggerUtils.explodeObjectQueryParameters(api);

		// THEN
		// @formatter:off
		then(names(api.getPaths().get("/a").getGet().getParameters()))
			.as("Object parameter without style or explode exploded, as those are the defaults")
			.containsExactly("location.country", "readingType")
			;
		then(api.getComponents().getSchemas())
			.as("Exploded schema removed; nested schema kept as a response still refers to it")
			.containsOnlyKeys("Location", "Result")
			;
		// @formatter:on
	}

	@Test
	@SuppressWarnings("rawtypes")
	public void explodeObjectQueryParameters_notExplodable() {
		// GIVEN
		Schema<?> obj = new ObjectSchema().addProperty("a", new StringSchema());
		// @formatter:off
		List<Parameter> given = List.of(
				new Parameter().in("query").name("noExplode").explode(false).schema(obj),
				new Parameter().in("query").name("deep").style(Parameter.StyleEnum.DEEPOBJECT)
						.schema(obj),
				new Parameter().in("header").name("header").schema(obj),
				new Parameter().in("query").name("map").schema(new MapSchema()),
				param("query", "simple"));
		OpenAPI api = new OpenAPI(SpecVersion.V31).paths(new Paths().addPathItem("/a",
				new PathItem().get(new Operation().parameters(new ArrayList<>(given)))));
		// @formatter:on

		// WHEN
		SwaggerUtils.explodeObjectQueryParameters(api);

		// THEN
		// @formatter:off
		then(api.getPaths().get("/a").getGet().getParameters())
			.as("Parameters that are not form-style exploded query objects with properties unchanged")
			.containsExactlyElementsOf(given)
			;
		// @formatter:on
	}

	@Test
	public void explodeObjectQueryParameters_inlineObject() {
		// GIVEN
		// @formatter:off
		Parameter criteria = new Parameter().in("query").name("criteria").schema(new ObjectSchema()
				.addProperty("a", new StringSchema())
				.addProperty("b", new StringSchema()));
		OpenAPI api = new OpenAPI(SpecVersion.V31).paths(new Paths().addPathItem("/a",
				new PathItem().get(new Operation().parameters(new ArrayList<>(List.of(criteria))))));
		// @formatter:on

		// WHEN
		SwaggerUtils.explodeObjectQueryParameters(api);

		// THEN
		// @formatter:off
		then(names(api.getPaths().get("/a").getGet().getParameters()))
			.as("Inline object schema exploded")
			.containsExactly("a", "b")
			;
		// @formatter:on
	}

}
