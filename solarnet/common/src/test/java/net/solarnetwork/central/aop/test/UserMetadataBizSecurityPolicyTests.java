/* ==================================================================
 * UserMetadataBizSecurityPolicyTests.java - 22/09/2026 5:23:14 pm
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

package net.solarnetwork.central.aop.test;

import static java.util.stream.Collectors.toSet;
import static net.javacrumbs.jsonunit.assertj.JsonAssertions.JSON;
import static net.solarnetwork.central.test.CommonDbTestUtils.insertUserMetadata;
import static net.solarnetwork.central.test.aop.SecuredProxies.securedProxy;
import static net.solarnetwork.codec.jackson.JsonUtils.getObjectFromJSON;
import static net.solarnetwork.util.ObjectUtils.nonnull;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenExceptionOfType;
import java.util.List;
import java.util.Set;
import java.util.stream.StreamSupport;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import net.solarnetwork.central.aop.UserMetadataSecurityAspect;
import net.solarnetwork.central.biz.UserMetadataBiz;
import net.solarnetwork.central.biz.dao.DaoUserMetadataBiz;
import net.solarnetwork.central.common.dao.jdbc.JdbcSolarNodeOwnershipDao;
import net.solarnetwork.central.common.dao.jdbc.JdbcUserMetadataDao;
import net.solarnetwork.central.dao.BasicUserMetadataFilter;
import net.solarnetwork.central.domain.UserMetadataEntity;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.SecurityTokenType;
import net.solarnetwork.central.test.AbstractJUnit5JdbcDaoTestSupport;
import net.solarnetwork.central.test.tenant.SecurityContextExtension;
import net.solarnetwork.central.test.tenant.TestActor;
import net.solarnetwork.central.test.tenant.TestTenant;
import net.solarnetwork.central.test.tenant.TestTenants;
import net.solarnetwork.central.test.tenant.TestToken;
import net.solarnetwork.domain.BasicSecurityPolicy;
import net.solarnetwork.domain.datum.GeneralDatumMetadata;

/**
 * Verify security policies are enforced on {@link UserMetadataBiz} with the
 * {@code UserMetadataSecurityAspect} aspect applied, using the database.
 *
 * @author matt
 * @version 1.3
 */
@ExtendWith(SecurityContextExtension.class)
public class UserMetadataBizSecurityPolicyTests extends AbstractJUnit5JdbcDaoTestSupport {

	/** Metadata with values both within and outside {@link #WRITE_PATHS}. */
	private static final String WRITE_META_JSON = """
			{
				"m":{"seen":1, "hidden":2, "obj":{"seen":3, "hidden":4}},
				"pm":{"watts":{"unit":"W", "scale":10}},
				"t":["a"]
			}
			""";

	private static final Set<String> WRITE_PATHS = Set.of("/m/seen", "/m/obj/seen", "/pm/watts/unit");

	private TestTenants tenants;
	private TestTenant a;
	private UserMetadataBiz biz;

	@BeforeEach
	public void setup() {
		tenants = new TestTenants();
		a = tenants.a();
		tenants.insert(jdbcTemplate);
		for ( TestTenant t : List.of(a, tenants.b()) ) {
			insertUserMetadata(jdbcTemplate, t.userId(), metadata());
		}
		final var dao = new JdbcUserMetadataDao(jdbcTemplate);
		biz = securedProxy((UserMetadataBiz) new DaoUserMetadataBiz(dao),
				new UserMetadataSecurityAspect(new JdbcSolarNodeOwnershipDao(jdbcTemplate))).proxy();
	}

	private static GeneralDatumMetadata metadata() {
		final GeneralDatumMetadata meta = new GeneralDatumMetadata();
		meta.putInfoValue("a", 1);
		meta.putInfoValue("b", 2);
		return meta;
	}

	private static BasicUserMetadataFilter users(Long... userIds) {
		final BasicUserMetadataFilter filter = new BasicUserMetadataFilter();
		filter.setUserIds(userIds);
		return filter;
	}

	private static Set<Long> userIds(Iterable<UserMetadataEntity> results) {
		return StreamSupport.stream(results.spliterator(), false).map(UserMetadataEntity::getUserId)
				.collect(toSet());
	}

	private void givenMetadata(String json) {
		jdbcTemplate.update("UPDATE solaruser.user_meta SET jdata = ?::jsonb WHERE user_id = ?", json,
				a.userId());
	}

	private List<String> savedMetadata() {
		return jdbcTemplate.queryForList("SELECT jdata::text FROM solaruser.user_meta WHERE user_id = ?",
				String.class, a.userId());
	}

	private void becomeWriteToken(Set<String> userMetadataPaths) {
		final TestToken token = a.newToken(SecurityTokenType.User,
				BasicSecurityPolicy.builder().withUserMetadataPaths(userMetadataPaths).build());
		token.insert(jdbcTemplate);
		TestActor.token("A metadata write token", token).become();
	}

	private static GeneralDatumMetadata meta(String json) {
		return nonnull(getObjectFromJSON(json, GeneralDatumMetadata.class), "Metadata");
	}

	@Test
	public void user_ownMetadata() {
		// GIVEN
		a.userActor().become();

		// WHEN
		var results = biz.findUserMetadata(users(a.userId()), null, null, null);

		// THEN
		// @formatter:off
		then(userIds(results))
			.as("Only the user's metadata returned")
			.containsExactly(a.userId())
			;
		// @formatter:on
	}

	@Test
	public void node_ownerMetadata() {
		// GIVEN
		a.nodeActor().become();

		// WHEN
		var results = biz.findUserMetadata(users(a.userId()), null, null, null);

		// THEN
		// @formatter:off
		then(userIds(results))
			.as("Node can read its owner's metadata")
			.containsExactly(a.userId())
			;
		// @formatter:on
	}

	@Test
	public void userMetadataPathsPolicy() {
		// GIVEN
		final TestToken token = a.newToken(SecurityTokenType.ReadNodeData,
				BasicSecurityPolicy.builder().withUserMetadataPaths(Set.of("/m/a")).build());
		token.insert(jdbcTemplate);
		TestActor.token("A metadata token", token).become();

		// WHEN
		var results = biz.findUserMetadata(users(a.userId()), null, null, null);

		// THEN
		// @formatter:off
		then(results)
			.as("User metadata returned")
			.hasSize(1)
			.first()
			.extracting(m -> nonnull(m.getMeta(), "Metadata").getInfo())
			.as("Only the policy metadata paths returned")
			.asInstanceOf(InstanceOfAssertFactories.MAP)
			.containsOnlyKeys("a")
			;
		// @formatter:on
	}

	@Test
	public void userMetadataPathsPolicy_noMatchingMetadataRemoved() {
		// GIVEN
		jdbcTemplate.update("""
				UPDATE solaruser.user_meta SET jdata = '{"m":{"b":2}}'::jsonb
				WHERE user_id = ?""", a.userId());

		final TestToken token = a.newToken(SecurityTokenType.ReadNodeData,
				BasicSecurityPolicy.builder().withUserMetadataPaths(Set.of("/m/a")).build());
		token.insert(jdbcTemplate);
		TestActor.token("A metadata token", token).become();

		// WHEN
		var results = biz.findUserMetadata(users(a.userId()), null, null, null);

		// THEN
		// @formatter:off
		then(results)
			.as("User without any metadata allowed by the policy removed from results")
			.isEmpty()
			;
		then(results.getReturnedResultCount())
			.as("Returned result count matches the restricted results")
			.isZero()
			;
		// @formatter:on
	}

	@Test
	public void add_userMetadataPathsPolicy() {
		// GIVEN
		givenMetadata(WRITE_META_JSON);
		becomeWriteToken(WRITE_PATHS);

		// WHEN
		biz.addUserMetadata(a.userId(), meta("""
				{"m":{"seen":10, "obj":{"seen":30}}, "pm":{"watts":{"unit":"kW"}}}
				"""));

		// THEN
		// @formatter:off
		then(savedMetadata())
			.as("Metadata allowed by the policy is merged and all other metadata is preserved")
			.singleElement()
			.asInstanceOf(JSON)
			.isEqualTo("""
				{
					"m":{"seen":10, "hidden":2, "obj":{"seen":30, "hidden":4}},
					"pm":{"watts":{"unit":"kW", "scale":10}},
					"t":["a"]
				}
				""")
			;
		// @formatter:on
	}

	@Test
	public void add_userMetadataPathsPolicy_otherPath() {
		// GIVEN
		givenMetadata(WRITE_META_JSON);
		becomeWriteToken(WRITE_PATHS);

		// WHEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as("Metadata outside the policy paths denied")
			.isThrownBy(() -> biz.addUserMetadata(a.userId(),
					meta("{\"m\":{\"seen\":10, \"hidden\":20}}")))
			.returns(AuthorizationException.Reason.ACCESS_DENIED, AuthorizationException::getReason)
			;

		// THEN
		then(savedMetadata())
			.as("No metadata is changed")
			.singleElement()
			.asInstanceOf(JSON)
			.isEqualTo(WRITE_META_JSON)
			;
		// @formatter:on
	}

	@Test
	public void store_userMetadataPathsPolicy() {
		// GIVEN
		givenMetadata(WRITE_META_JSON);
		becomeWriteToken(WRITE_PATHS);

		// WHEN
		biz.storeUserMetadata(a.userId(), meta("{\"m\":{\"seen\":10}}"));

		// THEN
		// @formatter:off
		then(savedMetadata())
			.as("Metadata allowed by the policy is replaced and all other metadata is preserved")
			.singleElement()
			.asInstanceOf(JSON)
			.isEqualTo("""
				{
					"m":{"seen":10, "hidden":2, "obj":{"hidden":4}},
					"pm":{"watts":{"scale":10}},
					"t":["a"]
				}
				""")
			;
		// @formatter:on
	}

	@Test
	public void store_userMetadataPathsPolicy_otherPath() {
		// GIVEN
		givenMetadata(WRITE_META_JSON);
		becomeWriteToken(WRITE_PATHS);

		// WHEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as("Metadata outside the policy paths denied")
			.isThrownBy(() -> biz.storeUserMetadata(a.userId(),
					meta("{\"m\":{\"seen\":10, \"hidden\":20}}")))
			.returns(AuthorizationException.Reason.ACCESS_DENIED, AuthorizationException::getReason)
			;

		// THEN
		then(savedMetadata())
			.as("No metadata is changed")
			.singleElement()
			.asInstanceOf(JSON)
			.isEqualTo(WRITE_META_JSON)
			;
		// @formatter:on
	}

	@Test
	public void remove_userMetadataPathsPolicy() {
		// GIVEN
		givenMetadata(WRITE_META_JSON);
		becomeWriteToken(WRITE_PATHS);

		// WHEN
		biz.removeUserMetadata(a.userId());

		// THEN
		// @formatter:off
		then(savedMetadata())
			.as("Metadata allowed by the policy is removed and all other metadata is preserved")
			.singleElement()
			.asInstanceOf(JSON)
			.isEqualTo("""
				{
					"m":{"hidden":2, "obj":{"hidden":4}},
					"pm":{"watts":{"scale":10}},
					"t":["a"]
				}
				""")
			;
		// @formatter:on
	}

	@Test
	public void remove_userMetadataPathsPolicy_allMetadata() {
		// GIVEN
		givenMetadata("{\"m\":{\"seen\":1}}");
		becomeWriteToken(WRITE_PATHS);

		// WHEN
		biz.removeUserMetadata(a.userId());

		// THEN
		// @formatter:off
		then(savedMetadata())
			.as("Metadata is deleted when the policy allows all of it")
			.isEmpty()
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "/m/*", "/m/**", "/m/*/seen", "/m/**/seen", "/m/obj/?een", "/**/hid*",
			"/pm/watts/*", "/t" })
	public void remove_userMetadataPathsPolicy_removesVisibleMetadata(String path) {
		// GIVEN
		final var filter = new BasicUserMetadataFilter();
		filter.setUserId(a.userId());
		givenMetadata(WRITE_META_JSON);
		becomeWriteToken(Set.of(path));

		final var before = biz.findUserMetadata(filter, null, null, null);

		// WHEN
		biz.removeUserMetadata(a.userId());

		// THEN
		// @formatter:off
		then(before)
			.as("Some metadata is visible before")
			.isNotEmpty()
			.allSatisfy(um -> then(um.getMeta()).isNotNull())
			;
		then(savedMetadata())
			.as("Metadata that is not visible is preserved")
			.isNotEmpty()
			;
		then(biz.findUserMetadata(filter, null, null, null))
			.as("No metadata is visible after")
			.allSatisfy(um -> then(um.getMeta()).isNull())
			;
		// @formatter:on
	}

}
