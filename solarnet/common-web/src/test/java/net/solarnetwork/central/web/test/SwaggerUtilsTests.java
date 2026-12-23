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

import static net.solarnetwork.central.web.SwaggerUtils.ACCESS_EXTENSION;
import static net.solarnetwork.central.web.SwaggerUtils.ACCESS_SERVER_VARIABLE;
import static net.solarnetwork.central.web.SwaggerUtils.TOKEN_SECURITY_HTTP_SCHEME;
import static net.solarnetwork.central.web.SwaggerUtils.TOKEN_SECURITY_SCHEME_NAME;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.SpecVersion;
import io.swagger.v3.oas.models.examples.Example;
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
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.servers.ServerVariable;
import io.swagger.v3.oas.models.tags.Tag;
import net.solarnetwork.central.web.SwaggerUtils;

/**
 * Test cases for the {@link SwaggerUtils} class.
 *
 * @author matt
 * @version 1.3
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

	private static List<String> serverUrls(@Nullable List<Server> servers) {
		return (servers == null ? null : servers.stream().map(Server::getUrl).toList());
	}

	@Test
	public void mergeAccessPaths() {
		// GIVEN
		// @formatter:off
		OpenAPI api = new OpenAPI()
				.servers(new ArrayList<>(List.of(new Server().url("http://localhost/ctx"))))
				.paths(new Paths()
				.addPathItem("/api/v1/pub/datum/list", new PathItem()
						.get(new Operation().operationId("datumList")))
				.addPathItem("/api/v1/sec/datum/list", new PathItem()
						.get(new Operation().operationId("datumList_1")
								.addSecurityItem(tokenRequirement())))
				.addPathItem("/api/v1/sec/nodes", new PathItem()
						.get(new Operation().operationId("nodeList")
								.addSecurityItem(tokenRequirement())))
				.addPathItem("/api/v1/pub/open", new PathItem()
						.get(new Operation().operationId("open"))));
		// @formatter:on

		// WHEN
		SwaggerUtils.mergeAccessPaths(api, "/ctx", "/api/v1");

		// THEN
		// @formatter:off
		then(api.getServers())
			.as("One server, with the access variable")
			.singleElement()
			.as("Relative URL ends in the access variable")
			.returns("/ctx/api/v1/{access}", from(Server::getUrl))
			.extracting(s -> s.getVariables().get(ACCESS_SERVER_VARIABLE))
			.as("Access variable is sec or pub")
			.returns(List.of("sec", "pub"), from(ServerVariable::getEnum))
			.as("Access variable is sec by default")
			.returns("sec", from(ServerVariable::getDefault))
			.as("Access variable described")
			.doesNotReturn(null, from(ServerVariable::getDescription))
			;
		then(api.getPaths())
			.as("Each path documented once, without the access prefix, in order")
			.containsExactly(
					Map.entry("/datum/list", api.getPaths().get("/datum/list")),
					Map.entry("/nodes", api.getPaths().get("/nodes")),
					Map.entry("/open", api.getPaths().get("/open")))
			;
		then(api.getPaths().get("/datum/list").getGet())
			.as("Operation under both prefixes takes the ID without a numeric suffix")
			.returns("datumList", from(Operation::getOperationId))
			.as("Token optional for an operation under both prefixes")
			.returns(List.of(tokenRequirement(), new SecurityRequirement()),
					from(Operation::getSecurity))
			.as("Operation under both prefixes uses the document's server")
			.returns(null, from(Operation::getServers))
			;
		then(api.getPaths().get("/nodes").getGet())
			.as("Secure-only operation keeps its ID")
			.returns("nodeList", from(Operation::getOperationId))
			.as("Secure-only operation still requires the token")
			.returns(List.of(tokenRequirement()), from(Operation::getSecurity))
			.as("Secure-only operation has its own secure server")
			.returns(List.of("/ctx/api/v1/sec"), from(op -> serverUrls(op.getServers())))
			;
		then(api.getPaths().get("/open").getGet())
			.as("Public-only operation has no security requirement")
			.returns(null, from(Operation::getSecurity))
			.as("Public-only operation has its own public server")
			.returns(List.of("/ctx/api/v1/pub"), from(op -> serverUrls(op.getServers())))
			;
		// @formatter:on
	}

	private static Map<String, Object> accessExtensions() {
		Map<String, Object> result = new LinkedHashMap<>(2);
		result.put(ACCESS_EXTENSION, "pub");
		result.put("x-other", "keep");
		return result;
	}

	@Test
	public void mergeAccessPaths_publicFirst() {
		// GIVEN
		// @formatter:off
		OpenAPI api = new OpenAPI().paths(new Paths()
				.addPathItem("/api/v1/pub/config", new PathItem()
						.get(new Operation().operationId("config")
								.extensions(accessExtensions())))
				.addPathItem("/api/v1/sec/config", new PathItem()
						.get(new Operation().operationId("config_1")
								.extensions(accessExtensions())
								.addSecurityItem(tokenRequirement()))));
		// @formatter:on

		// WHEN
		SwaggerUtils.mergeAccessPaths(api, "/ctx/", "/api/v1");

		// THEN
		// @formatter:off
		then(api.getPaths().get("/config").getGet())
			.as("Marked operation has its own servers, public first")
			.returns(List.of("/ctx/api/v1/pub", "/ctx/api/v1/sec"),
					from(op -> serverUrls(op.getServers())))
			.as("Access extension removed, other extensions kept")
			.returns(Map.of("x-other", "keep"), from(Operation::getExtensions))
			.as("Token optional")
			.returns(List.of(tokenRequirement(), new SecurityRequirement()),
					from(Operation::getSecurity))
			;
		// @formatter:on
	}

	@Test
	public void mergeAccessPaths_mixedMethods() {
		// GIVEN
		// @formatter:off
		OpenAPI api = new OpenAPI().paths(new Paths()
				.addPathItem("/api/v1/sec/meta", new PathItem()
						.get(new Operation().operationId("view_1"))
						.post(new Operation().operationId("update")))
				.addPathItem("/api/v1/pub/meta", new PathItem()
						.get(new Operation().operationId("view"))
						.delete(new Operation().operationId("remove"))));
		// @formatter:on

		// WHEN
		SwaggerUtils.mergeAccessPaths(api, "", "/api/v1");

		// THEN
		PathItem item = api.getPaths().get("/meta");
		// @formatter:off
		then(api.getServers())
			.as("Empty server URL gives a URL from the root")
			.singleElement()
			.returns("/api/v1/{access}", from(Server::getUrl))
			;
		then(item.getGet())
			.as("Operation under both prefixes merged")
			.returns("view", from(Operation::getOperationId))
			.returns(null, from(Operation::getServers))
			;
		then(item.getPost())
			.as("Operation only under the secure path has the secure server")
			.returns(List.of("/api/v1/sec"), from(op -> serverUrls(op.getServers())))
			;
		then(item.getDelete())
			.as("Operation only under the public path added, with the public server")
			.returns("remove", from(Operation::getOperationId))
			.returns(List.of("/api/v1/pub"), from(op -> serverUrls(op.getServers())))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource({ "list_1, list, list", "list_2, list, list", "other, list, other",
			"list_a, list, list_a", "list_, list, list_", "list1, list, list1", })
	public void mergeAccessPaths_operationId(String secureId, String publicId, String expected) {
		// GIVEN
		// @formatter:off
		OpenAPI api = new OpenAPI().paths(new Paths()
				.addPathItem("/api/v1/sec/a", new PathItem().get(new Operation().operationId(secureId)))
				.addPathItem("/api/v1/pub/a", new PathItem().get(new Operation().operationId(publicId))));
		// @formatter:on

		// WHEN
		SwaggerUtils.mergeAccessPaths(api, "", "/api/v1");

		// THEN
		// @formatter:off
		then(api.getPaths().get("/a").getGet().getOperationId())
			.as("Public ID used only when the secure ID is it with a numeric suffix")
			.isEqualTo(expected)
			;
		// @formatter:on
	}

	@Test
	public void mergeAccessPaths_otherPaths() {
		// GIVEN
		// @formatter:off
		OpenAPI api = new OpenAPI().paths(new Paths()
				.addPathItem("/ping", new PathItem().get(new Operation()))
				.addPathItem("/api/v1/sec/ping", new PathItem().get(new Operation()))
				.addPathItem("/api/v1/sec/nodes", new PathItem().get(new Operation())));
		// @formatter:on

		// WHEN
		SwaggerUtils.mergeAccessPaths(api, "/ctx", "/api/v1");

		// THEN
		// @formatter:off
		then(api.getPaths())
			.as("Path outside the base path kept; merged path that would clash keeps its full path")
			.containsOnlyKeys("/ping", "/api/v1/sec/ping", "/nodes")
			;
		then(serverUrls(api.getPaths().get("/ping").getGet().getServers()))
			.as("Path outside the base path has the application server")
			.containsExactly("/ctx")
			;
		then(serverUrls(api.getPaths().get("/api/v1/sec/ping").getGet().getServers()))
			.as("Unmerged secure path has the secure server")
			.containsExactly("/ctx/api/v1/sec")
			;
		// @formatter:on
	}

	@Test
	public void mergeAccessPaths_noAccessPaths() {
		// GIVEN
		List<Server> servers = List.of(new Server().url("http://localhost"));
		OpenAPI api = new OpenAPI().servers(servers)
				.paths(new Paths().addPathItem("/ping", new PathItem().get(new Operation())));

		// WHEN
		SwaggerUtils.mergeAccessPaths(api, "/ctx", "/api/v1");

		// THEN
		// @formatter:off
		then(api)
			.as("Servers unchanged without access paths")
			.returns(servers, from(OpenAPI::getServers))
			;
		then(api.getPaths().get("/ping").getGet().getServers())
			.as("Operation servers unchanged without access paths")
			.isNull()
			;
		// @formatter:on
	}

	@Test
	public void mergeAccessPaths_noPaths() {
		// GIVEN
		OpenAPI api = new OpenAPI()
				.servers(new ArrayList<>(List.of(new Server().url("http://localhost"))))
				.paths(new Paths());

		// WHEN
		SwaggerUtils.mergeAccessPaths(api, "/ctx/", "/api/v1");

		// THEN
		// @formatter:off
		then(serverUrls(api.getServers()))
			.as("Generated server replaced by the access server, though no paths to merge")
			.containsExactly("/ctx/api/v1/{access}")
			;
		then(api.getServers().getFirst().getVariables().get(ACCESS_SERVER_VARIABLE))
			.as("Access variable defaults to secure")
			.returns("sec", from(ServerVariable::getDefault))
			.as("Access variable offers secure then public")
			.returns(List.of("sec", "pub"), from(ServerVariable::getEnum))
			;
		then(api.getPaths())
			.as("Paths still empty")
			.isEmpty()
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

	@Test
	public void removeAliasPaths() {
		// GIVEN
		// @formatter:off
		OpenAPI api = new OpenAPI().paths(new Paths()
				.addPathItem("/user/meta", new PathItem()
						.get(new Operation().operationId("view"))
						.post(new Operation().operationId("add_1")))
				.addPathItem("/users/meta", new PathItem()
						.get(new Operation().operationId("view_1"))
						.post(new Operation().operationId("add"))
						.delete(new Operation().operationId("remove")))
				.addPathItem("/other", new PathItem().get(new Operation().operationId("other"))));
		// @formatter:on

		// WHEN
		SwaggerUtils.removeAliasPaths(api, Map.of("/user/meta", "/users/meta"));

		// THEN
		// @formatter:off
		then(api.getPaths())
			.as("Alias removed, other paths kept")
			.containsOnlyKeys("/users/meta", "/other")
			;
		then(api.getPaths().get("/users/meta"))
			.as("Operation IDs without the suffix used, whichever path had it")
			.returns("view", from(item -> item.getGet().getOperationId()))
			.returns("add", from(item -> item.getPost().getOperationId()))
			.as("Operation the alias does not have keeps its ID")
			.returns("remove", from(item -> item.getDelete().getOperationId()))
			;
		// @formatter:on
	}

	@Test
	public void removeAliasPaths_pathNotDocumented() {
		// GIVEN
		// @formatter:off
		OpenAPI api = new OpenAPI().paths(new Paths()
				.addPathItem("/user/meta", new PathItem().get(new Operation().operationId("view"))));
		// @formatter:on

		// WHEN
		SwaggerUtils.removeAliasPaths(api, Map.of("/user/meta", "/users/meta", "/a", "/b"));

		// THEN
		// @formatter:off
		then(api.getPaths())
			.as("Alias kept when the path it stands for is not documented")
			.containsOnlyKeys("/user/meta")
			;
		// @formatter:on
	}

	@Test
	public void removeAliasPaths_noPaths() {
		// GIVEN
		OpenAPI api = new OpenAPI();

		// WHEN
		SwaggerUtils.removeAliasPaths(api, Map.of("/user/meta", "/users/meta"));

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
		Example named = new Example().value("{}");
		// @formatter:off
		OpenAPI api = new OpenAPI().paths(new Paths()
				.addPathItem("/a", new PathItem()
						.get(new Operation().responses(new ApiResponses()
								.addApiResponse("200", new ApiResponse().content(new Content()
										.addMediaType("*/*", new MediaType().schema(ok).example("ex")
												.examples(Map.of("one", named)))))
								.addApiResponse("400", new ApiResponse().content(new Content()
										.addMediaType("application/json", json)
										.addMediaType("*/*", new MediaType().schema(err))))
								.addApiResponse("204", new ApiResponse())))));
		// @formatter:on

		// WHEN
		SwaggerUtils.replaceWildcardResponseMediaTypes(api,
				List.of("application/json", "application/geo+json", "text/csv"));

		// THEN
		ApiResponses responses = api.getPaths().get("/a").getGet().getResponses();
		// @formatter:off
		then(responses.get("200").getContent())
			.as("Wildcard replaced by the given media types, in order")
			.containsOnlyKeys("application/json", "application/geo+json", "text/csv")
			.allSatisfy((type, mt) -> {
				then(mt)
					.as("%s has the wildcard schema", type)
					.returns(ok, from(MediaType::getSchema))
					;
			})
			;
		then(responses.get("200").getContent()).as("JSON media types have the wildcard examples")
			.extractingByKeys("application/json", "application/geo+json")
			.allSatisfy(mt -> {
				then(mt)
					.returns("ex", from(MediaType::getExample))
					.returns(Map.of("one", named), from(MediaType::getExamples))
					;
			})
			;
		then(responses.get("200").getContent().get("text/csv"))
			.as("Other media types have no examples, as the examples are JSON")
			.returns(false, from(MediaType::getExampleSetFlag))
			.returns(null, from(MediaType::getExamples))
			;
		then(responses.get("400").getContent())
			.as("Declared media type kept; wildcard replaced by the media types not declared")
			.containsOnlyKeys("application/json", "application/geo+json", "text/csv")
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

	@Test
	public void replaceWildcardResponseMediaTypes_extension() {
		// GIVEN
		Schema<?> ok = new Schema<>().$ref("#/components/schemas/Ok");
		Map<String, Object> csvExtensions = new LinkedHashMap<>(2);
		csvExtensions.put(SwaggerUtils.RESPONSE_MEDIA_TYPES_EXTENSION, " text/csv, application/json ,");
		csvExtensions.put("x-other", "keep");
		Map<String, Object> noContentExtensions = new LinkedHashMap<>(1);
		noContentExtensions.put(SwaggerUtils.RESPONSE_MEDIA_TYPES_EXTENSION, "text/csv");
		// @formatter:off
		OpenAPI api = new OpenAPI().paths(new Paths()
				.addPathItem("/csv", new PathItem()
						.get(new Operation().extensions(csvExtensions).responses(new ApiResponses()
								.addApiResponse("200", new ApiResponse().content(new Content()
										.addMediaType("*/*", new MediaType().schema(ok)))))))
				.addPathItem("/plain", new PathItem()
						.get(new Operation().responses(new ApiResponses()
								.addApiResponse("200", new ApiResponse().content(new Content()
										.addMediaType("*/*", new MediaType().schema(ok)))))))
				.addPathItem("/none", new PathItem()
						.get(new Operation().extensions(noContentExtensions)
								.responses(new ApiResponses()
									.addApiResponse("204", new ApiResponse())))));
		// @formatter:on

		// WHEN
		SwaggerUtils.replaceWildcardResponseMediaTypes(api,
				List.of("application/json", "application/cbor"));

		// THEN
		Operation csv = api.getPaths().get("/csv").getGet();
		Operation plain = api.getPaths().get("/plain").getGet();
		Operation none = api.getPaths().get("/none").getGet();
		// @formatter:off
		then(csv.getResponses().get("200").getContent().keySet())
			.as("Extension media types added after the given ones, trimmed, without repeats")
			.containsExactly("application/json", "application/cbor", "text/csv")
			;
		then(csv.getResponses().get("200").getContent().get("text/csv"))
			.as("Added media type has the wildcard schema")
			.returns(ok, from(MediaType::getSchema))
			;
		then(csv.getExtensions())
			.as("Extension removed, other extensions kept")
			.containsOnlyKeys("x-other")
			;
		then(plain.getResponses().get("200").getContent().keySet())
			.as("Operation without the extension gets only the given media types")
			.containsExactly("application/json", "application/cbor")
			;
		then(none.getExtensions())
			.as("Extension removed from an operation without content, leaving no extensions")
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

	@SuppressWarnings("rawtypes")
	private static OpenAPI errorApi(Map<String, ApiResponse> responses, Map<String, Schema> schemas) {
		ApiResponses r = new ApiResponses();
		responses.forEach(r::addApiResponse);
		// @formatter:off
		return new OpenAPI().specVersion(SpecVersion.V31)
				.components(new Components().schemas(new LinkedHashMap<>(schemas)))
				.paths(new Paths().addPathItem("/a", new PathItem()
						.get(new Operation().responses(r))));
		// @formatter:on
	}

	private static ApiResponse refResponse(String description, String schemaName, String... mediaTypes) {
		Content content = new Content();
		for ( String type : mediaTypes ) {
			content.addMediaType(type,
					new MediaType().schema(new Schema<>().$ref("#/components/schemas/" + schemaName)));
		}
		return new ApiResponse().description(description).content(content);
	}

	@SuppressWarnings({ "rawtypes", "unchecked" })
	@Test
	public void describeErrorResponses() {
		// GIVEN
		ApiResponse ok = refResponse("OK", "Ok", "application/json");
		// @formatter:off
		Map<String, Schema> schemas = Map.of(
				"Ok", new ObjectSchema().addProperty("data", new StringSchema()),
				"ResultVoid", new ObjectSchema().addProperty("errors", new ArraySchema()
						.items(new Schema<>().$ref("#/components/schemas/ErrorDetail"))),
				"ErrorDetail", new ObjectSchema().addProperty("code", new StringSchema()));
		Map<String, ApiResponse> responses = new LinkedHashMap<>();
		responses.put("200", ok);
		responses.put("401", refResponse("Unauthorized", "ResultVoid", "application/json", "text/csv"));
		responses.put("422", refResponse("Unprocessable Content", "ResultVoid", "application/json"));
		responses.put("429", refResponse("Too Many Requests", "ResultVoid", "application/json"));
		// @formatter:on
		OpenAPI api = errorApi(responses, schemas);

		// WHEN
		SwaggerUtils.describeErrorResponses(api);

		// THEN
		ApiResponses result = api.getPaths().get("/a").getGet().getResponses();
		// @formatter:off
		then(result.get("200"))
			.as("Success response unchanged")
			.isSameAs(ok)
			.returns("OK", from(ApiResponse::getDescription))
			;
		then(result).as("Error responses described")
			.extractingByKeys("401", "422", "429")
			.extracting(ApiResponse::getDescription)
			.containsExactly(
					SwaggerUtils.ERROR_RESPONSE_DESCRIPTIONS.get("401"),
					SwaggerUtils.ERROR_RESPONSE_DESCRIPTIONS.get("422"),
					SwaggerUtils.ERROR_RESPONSE_DESCRIPTIONS.get("429"))
			;
		then(result.get("401").getContent())
			.as("Media types kept")
			.containsOnlyKeys("application/json", "text/csv")
			.allSatisfy((type, mt) -> {
				then(mt.getSchema())
					.as("%s has the error schema", type)
					.returns("#/components/schemas/Error", from(Schema::get$ref))
					;
			})
			;
		then(result.get("401").getHeaders())
			.as("Authentication headers referenced from the 401 response")
			.containsOnlyKeys("X-SN-ErrorMessage", "Accept-Signature", "WWW-Authenticate")
			.allSatisfy((name, header) -> {
				then(header.get$ref())
					.as("%s header refers to its component", name)
					.isEqualTo("#/components/headers/" + name)
					;
			})
			;
		then(result.get("422").getHeaders())
			.as("No headers on a 422 response")
			.isNull()
			;
		then(result.get("429").getHeaders())
			.as("Retry header referenced from the 429 response")
			.containsOnlyKeys("X-SN-Rate-Limit-Retry-After")
			;
		then(api.getComponents().getHeaders())
			.as("Headers declared once each")
			.containsOnlyKeys("X-SN-ErrorMessage", "Accept-Signature", "WWW-Authenticate",
					"X-SN-Rate-Limit-Retry-After")
			.allSatisfy((name, header) -> {
				then(header.getDescription()).as("%s header described", name).isNotBlank();
				then(header.getSchema()).as("%s header has a schema", name).isNotNull();
			})
			;
		then(api.getComponents().getSchemas())
			.as("Error schemas added, replaced schema removed, other schemas kept")
			.containsOnlyKeys("Ok", "Error", "ErrorDetail")
			;
		then(api.getComponents().getSchemas().get("Error").getProperties())
			.as("Error schema has the error response properties")
			.containsOnlyKeys("success", "code", "message", "errors", "timestamp", "status", "error",
					"path")
			;
		then(api.getComponents().getSchemas().get("ErrorDetail").getProperties())
			.as("Error detail schema replaced by the documented one")
			.containsOnlyKeys("location", "code", "message", "rejectedValue")
			;
		// @formatter:on
	}

	@SuppressWarnings("rawtypes")
	@Test
	public void describeErrorResponses_schemaStillReferenced() {
		// GIVEN
		// @formatter:off
		Map<String, Schema> schemas = Map.of(
				"ResultVoid", new ObjectSchema().addProperty("code", new StringSchema()));
		Map<String, ApiResponse> responses = new LinkedHashMap<>();
		responses.put("418", refResponse("I'm a teapot", "ResultVoid", "application/json"));
		responses.put("500", refResponse("Internal Server Error", "ResultVoid", "application/json"));
		// @formatter:on
		OpenAPI api = errorApi(responses, schemas);

		// WHEN
		SwaggerUtils.describeErrorResponses(api);

		// THEN
		ApiResponses result = api.getPaths().get("/a").getGet().getResponses();
		// @formatter:off
		then(result.get("418"))
			.as("Other status code unchanged")
			.returns("I'm a teapot", from(ApiResponse::getDescription))
			;
		then(result.get("418").getContent().get("application/json").getSchema())
			.as("Other status code keeps its schema")
			.returns("#/components/schemas/ResultVoid", from(Schema::get$ref))
			;
		then(result.get("500").getHeaders())
			.as("No headers on a 500 response")
			.isNull()
			;
		then(api.getComponents().getSchemas())
			.as("Replaced schema kept, as another response still refers to it")
			.containsKeys("ResultVoid", "Error")
			;
		// @formatter:on
	}

	@Test
	public void describeErrorResponses_noErrorResponses() {
		// GIVEN
		OpenAPI api = errorApi(Map.of("200", refResponse("OK", "Ok", "application/json")),
				Map.of("Ok", new ObjectSchema()));

		// WHEN
		SwaggerUtils.describeErrorResponses(api);

		// THEN
		// @formatter:off
		then(api.getComponents().getSchemas())
			.as("No error schema added without error responses")
			.containsOnlyKeys("Ok")
			;
		then(api.getComponents().getHeaders())
			.as("No headers added without error responses")
			.isNull()
			;
		// @formatter:on
	}

	private static Schema<?> ref(String name) {
		return new Schema<>().$ref("#/components/schemas/" + name);
	}

	@SuppressWarnings("rawtypes")
	private static Schema<?> envelope(Schema data) {
		ObjectSchema s = new ObjectSchema();
		s.addProperty("success", new Schema<>().types(Set.of("boolean")));
		s.addProperty("code", new StringSchema());
		s.addProperty("message", new StringSchema());
		s.addProperty("errors", new ArraySchema().items(ref("ErrorDetail")));
		if ( data != null ) {
			s.addProperty("data", data);
		}
		return s;
	}

	private static Schema<?> page(String itemName) {
		ObjectSchema s = new ObjectSchema();
		s.addProperty("returnedResultCount", new IntegerSchema());
		s.addProperty("totalResults", new IntegerSchema());
		s.addProperty("startingOffset", new IntegerSchema());
		s.addProperty("results", new ArraySchema().items(ref(itemName)));
		return s;
	}

	@SuppressWarnings({ "rawtypes", "unchecked" })
	@Test
	public void renameEnvelopeSchemas() {
		// GIVEN
		// @formatter:off
		Map<String, Schema> schemas = new LinkedHashMap<>();
		schemas.put("Thing", new ObjectSchema().addProperty("name", new StringSchema()));
		schemas.put("FilterResultsThingLong", page("Thing"));
		schemas.put("ResultFilterResultsThingLong", envelope(ref("FilterResultsThingLong")));
		schemas.put("ResultThing", envelope(ref("Thing")));
		schemas.put("ResultListThing", envelope(new ArraySchema().items(ref("Thing"))));
		schemas.put("ResultIterableThing", envelope(new ArraySchema().items(ref("Thing"))));
		schemas.put("ResultCollectionLong", envelope(new ArraySchema().items(new IntegerSchema())));
		schemas.put("ResultVoid", envelope(new Schema<>()));
		schemas.put("ResultObject", envelope(new Schema<>()));
		schemas.put("Holder", new ObjectSchema().addProperty("thing", ref("ResultThing")));
		OpenAPI api = new OpenAPI().specVersion(SpecVersion.V31)
				.components(new Components().schemas(schemas))
				.paths(new Paths()
					.addPathItem("/a", new PathItem().get(new Operation().responses(new ApiResponses()
						.addApiResponse("200", refResponse("OK", "ResultFilterResultsThingLong",
								"application/json", "text/xml")))))
					.addPathItem("/b", new PathItem().post(new Operation()
						.requestBody(new io.swagger.v3.oas.models.parameters.RequestBody()
								.content(new Content().addMediaType("application/json",
										new MediaType().schema(ref("Holder")))))
						.responses(new ApiResponses()
							.addApiResponse("200", refResponse("OK", "ResultVoid", "application/json"))
							.addApiResponse("201", refResponse("Created", "ResultListThing",
									"application/json"))))));
		// @formatter:on

		// WHEN
		Map<String, String> result = SwaggerUtils.renameEnvelopeSchemas(api);

		// THEN
		// @formatter:off
		then(result)
			.as("Renames returned")
			.containsExactlyInAnyOrderEntriesOf(Map.of(
					"FilterResultsThingLong", "ThingPagedResults",
					"ResultFilterResultsThingLong", "ThingPagedListResult",
					"ResultThing", "ThingResult",
					"ResultListThing", "ThingListResult",
					"ResultIterableThing", "ThingListResult",
					"ResultCollectionLong", "LongListResult",
					"ResultVoid", "Result",
					"ResultObject", "ObjectResult"))
			;
		Map<String, Schema> renamed = api.getComponents().getSchemas();
		then(renamed)
			.as("Envelopes renamed, the same ones shared, other schemas kept")
			.containsOnlyKeys("Thing", "Holder", "ThingPagedResults", "ThingPagedListResult",
					"ThingResult", "ThingListResult", "LongListResult", "Result", "ObjectResult")
			;
		then(renamed.get("ThingPagedListResult"))
			.as("Paged list result has the result properties without errors, and its data")
			.returns(List.of("success"), from(Schema::getRequired))
			.extracting(s -> List.copyOf(s.getProperties().keySet()))
			.isEqualTo(List.of("success", "code", "message", "data"))
			;
		then(((Schema) renamed.get("ThingPagedListResult").getProperties().get("success"))
				.getDescription())
			.as("Result properties described")
			.isEqualTo("Indicates if the request was processed successfully.")
			;
		then((Schema) renamed.get("ThingPagedListResult").getProperties().get("data"))
			.as("Data refers to the renamed page")
			.returns("#/components/schemas/ThingPagedResults", from(Schema::get$ref))
			;
		then(renamed.get("ThingPagedResults"))
			.as("Page described after its items")
			.returns("A page of `Thing` results.", from(Schema::getDescription))
			.extracting(s -> List.copyOf(s.getProperties().keySet()))
			.isEqualTo(List.of("totalResults", "startingOffset", "returnedResultCount", "results"))
			;
		then(((Schema) renamed.get("ThingPagedResults").getProperties().get("totalResults"))
				.getDescription())
			.as("Paging properties described")
			.isEqualTo("The total number of results available, if known.")
			;
		then(renamed.get("Result").getProperties())
			.as("Void result has no data")
			.containsOnlyKeys("success", "code", "message")
			;
		then((Schema) renamed.get("Holder").getProperties().get("thing"))
			.as("Reference in a component schema renamed")
			.returns("#/components/schemas/ThingResult", from(Schema::get$ref))
			;
		then(api.getPaths().get("/a").getGet().getResponses().get("200").getContent())
			.as("References in every response media type renamed")
			.allSatisfy((type, mt) -> {
				then(mt.getSchema().get$ref())
					.as("%s schema", type)
					.isEqualTo("#/components/schemas/ThingPagedListResult");
			})
			;
		then(api.getPaths().get("/b").getPost().getResponses())
			.as("References in each response renamed")
			.extractingByKeys("200", "201")
			.extracting(r -> r.getContent().get("application/json").getSchema().get$ref())
			.containsExactly("#/components/schemas/Result", "#/components/schemas/ThingListResult")
			;
		// @formatter:on
	}

	@SuppressWarnings({ "rawtypes", "unchecked" })
	@Test
	public void renameEnvelopeSchemas_nameTaken() {
		// GIVEN
		// @formatter:off
		Map<String, Schema> schemas = new LinkedHashMap<>();
		schemas.put("Thing", new ObjectSchema().addProperty("name", new StringSchema()));
		schemas.put("ThingResult", new ObjectSchema().addProperty("outcome", new StringSchema()));
		schemas.put("ResultThing", envelope(ref("Thing")));
		OpenAPI api = new OpenAPI().specVersion(SpecVersion.V31)
				.components(new Components().schemas(schemas))
				.paths(new Paths().addPathItem("/a", new PathItem().get(new Operation()
						.responses(new ApiResponses().addApiResponse("200",
								refResponse("OK", "ResultThing", "application/json"))))));
		// @formatter:on

		// WHEN
		Map<String, String> result = SwaggerUtils.renameEnvelopeSchemas(api);

		// THEN
		// @formatter:off
		then(result)
			.as("Nothing renamed")
			.isEmpty()
			;
		then(api.getComponents().getSchemas())
			.as("Envelope keeps its name when another schema has the new one")
			.containsOnlyKeys("Thing", "ThingResult", "ResultThing")
			;
		then(api.getComponents().getSchemas().get("ThingResult").getProperties())
			.as("Other schema unchanged")
			.containsOnlyKeys("outcome")
			;
		then(api.getPaths().get("/a").getGet().getResponses().get("200").getContent()
				.get("application/json").getSchema().get$ref())
			.as("Reference unchanged")
			.isEqualTo("#/components/schemas/ResultThing")
			;
		// @formatter:on
	}

	@Test
	public void renameEnvelopeSchemas_noSchemas() {
		// GIVEN
		OpenAPI api = new OpenAPI().specVersion(SpecVersion.V31);

		// WHEN
		Map<String, String> result = SwaggerUtils.renameEnvelopeSchemas(api);

		// THEN
		then(result).as("Nothing renamed").isEmpty();
	}

}
