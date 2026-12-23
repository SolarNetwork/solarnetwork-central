/* ==================================================================
 * SecurityPolicyMetadataEditorTests.java - 24/12/2026 9:45:00 am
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

package net.solarnetwork.central.security.test;

import static net.javacrumbs.jsonunit.assertj.JsonAssertions.JSON;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static net.solarnetwork.codec.jackson.JsonUtils.getJSONString;
import static net.solarnetwork.codec.jackson.JsonUtils.getObjectFromJSON;
import static net.solarnetwork.util.ObjectUtils.nonnull;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenExceptionOfType;
import java.util.Set;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.SecurityPolicyMetadataEditor;
import net.solarnetwork.central.security.SecurityPolicyMetadataType;
import net.solarnetwork.central.security.SecurityTokenType;
import net.solarnetwork.central.security.SecurityUtils;
import net.solarnetwork.central.test.tenant.SecurityContextExtension;
import net.solarnetwork.domain.BasicSecurityPolicy;
import net.solarnetwork.domain.datum.GeneralDatumMetadata;

/**
 * Test cases for the {@link SecurityPolicyMetadataEditor} class.
 *
 * @author matt
 * @version 1.0
 */
@ExtendWith(SecurityContextExtension.class)
public class SecurityPolicyMetadataEditorTests {

	private static final String EXISTING_JSON = """
			{
				"m":{"a":1, "b":2, "obj":{"a":3, "b":4}, "list":[1, 2]},
				"pm":{"watts":{"unit":"W", "scale":10}},
				"t":["x"]
			}
			""";

	private static SecurityPolicyMetadataEditor editor(String... paths) {
		return new SecurityPolicyMetadataEditor(Set.of(paths));
	}

	private static GeneralDatumMetadata meta(String json) {
		return nonnull(getObjectFromJSON(json, GeneralDatumMetadata.class), "Metadata");
	}

	private static void thenJson(String description, @Nullable GeneralDatumMetadata result,
			String expectedJson) {
		then(getJSONString(result)).as(description).asInstanceOf(JSON).isEqualTo(expectedJson);
	}

	private static void thenDenied(String description, String path, ThrowingCallable call) {
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as(description)
			.isThrownBy(call)
			.returns(AuthorizationException.Reason.ACCESS_DENIED, AuthorizationException::getReason)
			.returns(path, AuthorizationException::getId)
			;
		// @formatter:on
	}

	@Test
	public void noLimit() {
		// GIVEN
		final var editor = editor();
		final GeneralDatumMetadata existing = meta(EXISTING_JSON);

		// THEN
		thenJson("Metadata merged", editor.add(existing, meta("{\"m\":{\"a\":10, \"obj\":{\"a\":30}}}")),
				"""
						{
							"m":{"a":10, "b":2, "obj":{"a":30}, "list":[1, 2]},
							"pm":{"watts":{"unit":"W", "scale":10}},
							"t":["x"]
						}
						""");
		thenJson("Metadata replaced", editor.replace(existing, meta("{\"m\":{\"a\":10}}")),
				"{\"m\":{\"a\":10}}");
		then(editor.remove(existing)).as("Metadata removed").isNull();
		thenJson("Existing metadata not modified", existing, EXISTING_JSON);
	}

	@Test
	public void noExisting() {
		// GIVEN
		final var editor = editor("/m/a");
		final GeneralDatumMetadata meta = meta("{\"m\":{\"a\":1}}");

		// THEN
		then(editor.add(null, meta)).as("Metadata added").isEqualTo(meta);
		then(editor.replace(null, meta)).as("Metadata replaced").isEqualTo(meta);
		then(editor.remove(null)).as("Nothing to remove").isNull();
	}

	@Test
	public void add_preservesOtherValues() {
		// GIVEN
		final GeneralDatumMetadata existing = meta(EXISTING_JSON);

		// WHEN
		final var result = editor("/m/a", "/m/obj/a", "/pm/watts/unit").add(existing, meta("""
				{"m":{"obj":{"a":30}}, "pm":{"watts":{"unit":"kW"}}}
				"""));

		// THEN
		thenJson("Allowed values merged, all others preserved", result, """
				{
					"m":{"a":1, "b":2, "obj":{"a":30, "b":4}, "list":[1, 2]},
					"pm":{"watts":{"unit":"kW", "scale":10}},
					"t":["x"]
				}
				""");
		thenJson("Existing metadata not modified", existing, EXISTING_JSON);
	}

	@Test
	public void add_nullRemovesAllowedValue() {
		// WHEN
		final var result = editor("/m/a", "/pm/watts/unit").add(meta(EXISTING_JSON), meta("""
				{"m":{"a":null}, "pm":{"watts":{"unit":null}}}
				"""));

		// THEN
		thenJson("Allowed values removed, all others preserved", result, """
				{
					"m":{"b":2, "obj":{"a":3, "b":4}, "list":[1, 2]},
					"pm":{"watts":{"scale":10}},
					"t":["x"]
				}
				""");
	}

	@Test
	public void add_noChange() {
		// GIVEN
		final GeneralDatumMetadata existing = meta(EXISTING_JSON);

		// WHEN
		final var result = editor("/m/a").add(existing, meta("{\"m\":{\"a\":1}}"));

		// THEN
		// @formatter:off
		then(result)
			.as("Adding an existing value equals the existing metadata")
			.isEqualTo(existing)
			;
		// @formatter:on
	}

	@Test
	public void replace_preservesOtherValues() {
		// WHEN
		final var result = editor("/m/a", "/m/obj/a", "/m/new", "/pm/watts/unit")
				.replace(meta(EXISTING_JSON), meta("{\"m\":{\"a\":10, \"new\":[3]}}"));

		// THEN
		thenJson("Allowed values replaced, all others preserved", result, """
				{
					"m":{"a":10, "b":2, "obj":{"b":4}, "list":[1, 2], "new":[3]},
					"pm":{"watts":{"scale":10}},
					"t":["x"]
				}
				""");
	}

	@Test
	public void remove_preservesOtherValues() {
		// WHEN
		final var result = editor("/m/a", "/m/list", "/m/obj/*", "/t").remove(meta(EXISTING_JSON));

		// THEN
		thenJson("Allowed values removed, all others preserved", result, """
				{
					"m":{"b":2},
					"pm":{"watts":{"unit":"W", "scale":10}}
				}
				""");
	}

	@Test
	public void remove_allValues() {
		// THEN
		// @formatter:off
		then(editor("/m/**", "/pm/*/*", "/t").remove(meta(EXISTING_JSON)))
			.as("Nothing remains when all values are allowed")
			.isNull()
			;
		// @formatter:on
	}

	@Test
	public void remove_noAllowedValues() {
		// GIVEN
		final GeneralDatumMetadata existing = meta(EXISTING_JSON);

		// THEN
		// @formatter:off
		then(editor("/m/other").remove(existing))
			.as("Metadata without any allowed value is unchanged")
			.isEqualTo(existing)
			;
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			{"m":{"b":20}}                 | /m/b
			{"m":{"a":10, "b":20}}         | /m/b
			{"m":{"b":null}}               | /m/b
			{"m":{"b":{}}}                 | /m/b
			{"m":{"b":[]}}                 | /m/b
			{"m":{"obj":{"a":30, "b":40}}} | /m/obj/b
			{"m":{"obj":5}}                | /m/obj
			{"m":{"obj":{"a":{"b":5}}}}    | /m/obj/a/b
			{"pm":{"watts":{"unit":"W"}}}  | /pm/watts/unit
			{"t":["y"]}                    | /t
			{"m":{"":{"a":1}}}             | /m//a
			""")
	public void otherPath_denied(String json, String deniedPath) {
		// GIVEN
		final var editor = editor("/m/a", "/m/obj/a");

		// THEN
		thenDenied("Add value outside the policy paths", deniedPath,
				() -> editor.add(meta(EXISTING_JSON), meta(json)));
		thenDenied("Add value outside the policy paths, without any existing metadata", deniedPath,
				() -> editor.add(null, meta(json)));
		thenDenied("Replace with value outside the policy paths", deniedPath,
				() -> editor.replace(meta(EXISTING_JSON), meta(json)));
		thenDenied("Replace with value outside the policy paths, without any existing metadata",
				deniedPath, () -> editor.replace(null, meta(json)));
	}

	@ParameterizedTest
	@ValueSource(strings = { "{}", "{\"m\":{}}", "{\"m\":null, \"pm\":{}, \"t\":[]}" })
	public void noValues_allowed(String json) {
		// GIVEN
		final var editor = editor("/m/a");
		final GeneralDatumMetadata existing = meta("{\"m\":{\"a\":1, \"b\":2}}");

		// THEN
		thenJson("Adding nothing changes nothing", editor.add(existing, meta(json)),
				"{\"m\":{\"a\":1, \"b\":2}}");
		thenJson("Replacing with nothing removes only the allowed values",
				editor.replace(existing, meta(json)), "{\"m\":{\"b\":2}}");
	}

	@Test
	public void tags_allowed() {
		// GIVEN
		final var editor = editor("/t");
		final GeneralDatumMetadata existing = meta("{\"m\":{\"a\":1}, \"t\":[\"x\"]}");
		final GeneralDatumMetadata meta = meta("{\"t\":[\"y\"]}");

		// THEN
		thenJson("Tags added", editor.add(existing, meta), "{\"m\":{\"a\":1}, \"t\":[\"x\", \"y\"]}");
		thenJson("Tags replaced", editor.replace(existing, meta), "{\"m\":{\"a\":1}, \"t\":[\"y\"]}");
		thenJson("Tags removed", editor.remove(existing), "{\"m\":{\"a\":1}}");
	}

	@Test
	public void valueInPlaceOfOtherObject_denied() {
		// GIVEN the policy allows a value at /m/obj, but not the values within the object there
		final var editor = editor("/m/obj");
		final GeneralDatumMetadata existing = meta("{\"m\":{\"obj\":{\"a\":1}}}");
		final GeneralDatumMetadata meta = meta("{\"m\":{\"obj\":5}}");

		// THEN
		thenDenied("Add would replace values outside the policy paths", "/m/obj",
				() -> editor.add(existing, meta));
		thenDenied("Replace would replace values outside the policy paths", "/m/obj",
				() -> editor.replace(existing, meta));
		then(editor.remove(existing)).as("Values outside the policy paths not removed")
				.isEqualTo(existing);
	}

	@Test
	public void objectInPlaceOfOtherValue_denied() {
		// GIVEN the policy allows values within an object at /m/obj, but not the value there
		final var editor = editor("/m/obj/*");
		final GeneralDatumMetadata existing = meta("{\"m\":{\"obj\":5}}");
		final GeneralDatumMetadata meta = meta("{\"m\":{\"obj\":{\"a\":1}}}");

		// THEN
		thenDenied("Add would replace value outside the policy paths", "/m/obj",
				() -> editor.add(existing, meta));
		thenDenied("Replace would replace value outside the policy paths", "/m/obj",
				() -> editor.replace(existing, meta));
	}

	@Test
	public void valueUnderEmptyKey_preserved() {
		// GIVEN
		final GeneralDatumMetadata existing = meta("{\"m\":{\"a\":1, \"\":{\"a\":2}}}");

		// THEN
		thenJson("Value under an empty key is not mistaken for an allowed value",
				editor("/m/a").remove(existing), "{\"m\":{\"\":{\"a\":2}}}");
	}

	@Test
	public void forActivePolicy() {
		// GIVEN
		final GeneralDatumMetadata existing = meta("{\"m\":{\"n\":1, \"u\":2}}");
		SecurityUtils.becomeToken(randomString(), SecurityTokenType.User, randomLong(),
				BasicSecurityPolicy.builder().withNodeMetadataPaths(Set.of("/m/n"))
						.withUserMetadataPaths(Set.of("/m/u")).build());

		// THEN
		thenJson(
				"Node metadata paths of token applied", SecurityPolicyMetadataEditor
						.forActivePolicy(SecurityPolicyMetadataType.Node).remove(existing),
				"{\"m\":{\"u\":2}}");
		thenJson(
				"User metadata paths of token applied", SecurityPolicyMetadataEditor
						.forActivePolicy(SecurityPolicyMetadataType.User).remove(existing),
				"{\"m\":{\"n\":1}}");
	}

	@Test
	public void forActivePolicy_noPaths() {
		// GIVEN
		final GeneralDatumMetadata existing = meta("{\"m\":{\"n\":1, \"u\":2}}");
		SecurityUtils.becomeToken(randomString(), SecurityTokenType.User, randomLong(),
				BasicSecurityPolicy.builder().withNodeMetadataPaths(Set.of("/m/n")).build());

		// THEN
		// @formatter:off
		then(SecurityPolicyMetadataEditor.forActivePolicy(SecurityPolicyMetadataType.User).remove(existing))
			.as("Policy without user metadata paths does not limit user metadata")
			.isNull()
			;
		// @formatter:on
	}

	@Test
	public void forActivePolicy_noPolicy() {
		// GIVEN
		final GeneralDatumMetadata existing = meta("{\"m\":{\"n\":1, \"u\":2}}");
		SecurityUtils.becomeUser(randomString() + "@localhost", "Test User", randomLong());

		// THEN
		// @formatter:off
		then(SecurityPolicyMetadataEditor.forActivePolicy(SecurityPolicyMetadataType.User).remove(existing))
			.as("Actor without a policy is not limited")
			.isNull()
			;
		// @formatter:on
	}

}
