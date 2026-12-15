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
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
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

}
