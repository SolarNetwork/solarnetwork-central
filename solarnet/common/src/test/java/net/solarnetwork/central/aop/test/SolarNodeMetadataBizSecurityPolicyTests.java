/* ==================================================================
 * SolarNodeMetadataBizSecurityPolicyTests.java - 22/09/2026 5:23:14 pm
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
import static net.solarnetwork.central.test.CommonDbTestUtils.insertNodeMetadata;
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
import net.solarnetwork.central.aop.NodeMetadataSecurityAspect;
import net.solarnetwork.central.biz.SolarNodeMetadataBiz;
import net.solarnetwork.central.biz.dao.DaoSolarNodeMetadataBiz;
import net.solarnetwork.central.common.dao.jdbc.JdbcSolarNodeMetadataDao;
import net.solarnetwork.central.common.dao.jdbc.JdbcSolarNodeOwnershipDao;
import net.solarnetwork.central.domain.SolarNodeMetadata;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.SecurityTokenType;
import net.solarnetwork.central.support.FilterSupport;
import net.solarnetwork.central.test.AbstractJUnit5JdbcDaoTestSupport;
import net.solarnetwork.central.test.tenant.SecurityContextExtension;
import net.solarnetwork.central.test.tenant.TestActor;
import net.solarnetwork.central.test.tenant.TestTenant;
import net.solarnetwork.central.test.tenant.TestTenants;
import net.solarnetwork.central.test.tenant.TestToken;
import net.solarnetwork.domain.BasicSecurityPolicy;
import net.solarnetwork.domain.datum.GeneralDatumMetadata;

/**
 * Verify security policies are enforced on {@link SolarNodeMetadataBiz} with
 * the {@code NodeMetadataSecurityAspect} aspect applied, using the database.
 *
 * @author matt
 * @version 2.1
 */
@ExtendWith(SecurityContextExtension.class)
public class SolarNodeMetadataBizSecurityPolicyTests extends AbstractJUnit5JdbcDaoTestSupport {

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
	private TestTenant b;
	private SolarNodeMetadataBiz biz;

	@BeforeEach
	public void setup() {
		tenants = new TestTenants();
		a = tenants.a();
		b = tenants.b();
		tenants.insert(jdbcTemplate);
		for ( TestTenant t : List.of(a, b) ) {
			for ( Long nodeId : t.nodeIds() ) {
				insertNodeMetadata(jdbcTemplate, nodeId, metadata());
			}
		}
		final var dao = new JdbcSolarNodeMetadataDao(jdbcTemplate);
		biz = securedProxy((SolarNodeMetadataBiz) new DaoSolarNodeMetadataBiz(dao),
				new NodeMetadataSecurityAspect(new JdbcSolarNodeOwnershipDao(jdbcTemplate))).proxy();
	}

	private static GeneralDatumMetadata metadata() {
		final GeneralDatumMetadata meta = new GeneralDatumMetadata();
		meta.putInfoValue("a", 1);
		meta.putInfoValue("b", 2);
		return meta;
	}

	private static FilterSupport nodes(Long... nodeIds) {
		final FilterSupport filter = new FilterSupport();
		filter.setNodeIds(nodeIds);
		return filter;
	}

	private static Set<Long> nodeIds(Iterable<SolarNodeMetadata> results) {
		return StreamSupport.stream(results.spliterator(), false).map(SolarNodeMetadata::getId)
				.collect(toSet());
	}

	private void givenMetadata(String json) {
		jdbcTemplate.update("UPDATE solarnet.sn_node_meta SET jdata = ?::jsonb WHERE node_id = ?", json,
				a.privateNodeId());
	}

	private List<String> savedMetadata() {
		return jdbcTemplate.queryForList(
				"SELECT jdata::text FROM solarnet.sn_node_meta WHERE node_id = ?", String.class,
				a.privateNodeId());
	}

	private void becomeWriteToken(Set<String> nodeMetadataPaths) {
		final TestToken token = a.newToken(SecurityTokenType.User,
				BasicSecurityPolicy.builder().withNodeMetadataPaths(nodeMetadataPaths).build());
		token.insert(jdbcTemplate);
		TestActor.token("A metadata write token", token).become();
	}

	private static GeneralDatumMetadata meta(String json) {
		return nonnull(getObjectFromJSON(json, GeneralDatumMetadata.class), "Metadata");
	}

	@Test
	public void user_otherUserNodeRemoved() {
		// GIVEN
		a.userActor().become();

		// WHEN
		var results = biz.findSolarNodeMetadata(nodes(a.privateNodeId(), b.privateNodeId()), null, null,
				null);

		// THEN
		// @formatter:off
		then(nodeIds(results))
			.as("Other user's node removed from query")
			.containsExactly(a.privateNodeId())
			;
		// @formatter:on
	}

	@Test
	public void restrictedToken_policyNodeOnly() {
		// GIVEN
		a.restrictedTokenActor().become();

		// WHEN
		var results = biz.findSolarNodeMetadata(nodes(a.privateNodeId(), a.otherPrivateNodeId()), null,
				null, null);

		// THEN
		// @formatter:off
		then(nodeIds(results))
			.as("Only the policy node metadata returned")
			.containsExactly(a.otherPrivateNodeId())
			;
		// @formatter:on
	}

	@Test
	public void anonymous_publicNodeReadable() {
		// GIVEN
		tenants.anonymous().become();

		// WHEN
		var results = biz.findSolarNodeMetadata(nodes(a.publicNodeId(), a.privateNodeId()), null, null,
				null);

		// THEN
		// @formatter:off
		then(nodeIds(results))
			.as("Only public node metadata returned")
			.containsExactly(a.publicNodeId())
			;
		// @formatter:on
	}

	@Test
	public void nodeMetadataPathsPolicy() {
		// GIVEN
		final TestToken token = a.newToken(SecurityTokenType.ReadNodeData,
				BasicSecurityPolicy.builder().withNodeMetadataPaths(Set.of("/m/a")).build());
		token.insert(jdbcTemplate);
		TestActor.token("A metadata token", token).become();

		// WHEN
		var results = biz.findSolarNodeMetadata(nodes(a.privateNodeId()), null, null, null);

		// THEN
		// @formatter:off
		then(results)
			.as("Node metadata returned")
			.hasSize(1)
			.first()
			.extracting(m -> nonnull(m.getMetadata(), "Metadata").getInfo())
			.as("Only the policy metadata paths returned")
			.asInstanceOf(InstanceOfAssertFactories.MAP)
			.containsOnlyKeys("a")
			;
		// @formatter:on
	}

	@Test
	public void nodeMetadataPathsPolicy_noMatchingMetadataRemoved() {
		// GIVEN
		jdbcTemplate.update("""
				UPDATE solarnet.sn_node_meta SET jdata = '{"m":{"b":2}}'::jsonb
				WHERE node_id = ?""", a.otherPrivateNodeId());

		final TestToken token = a.newToken(SecurityTokenType.ReadNodeData,
				BasicSecurityPolicy.builder().withNodeMetadataPaths(Set.of("/m/a")).build());
		token.insert(jdbcTemplate);
		TestActor.token("A metadata token", token).become();

		// WHEN
		var results = biz.findSolarNodeMetadata(nodes(a.privateNodeId(), a.otherPrivateNodeId()), null,
				null, null);

		// THEN
		// @formatter:off
		then(nodeIds(results))
			.as("Node without any metadata allowed by the policy removed from results")
			.containsExactly(a.privateNodeId())
			;
		then(results.getReturnedResultCount())
			.as("Returned result count matches the restricted results")
			.isEqualTo(1)
			;
		// @formatter:on
	}

	@Test
	public void add_nodeMetadataPathsPolicy() {
		// GIVEN
		givenMetadata(WRITE_META_JSON);
		becomeWriteToken(WRITE_PATHS);

		// WHEN
		biz.addSolarNodeMetadata(a.privateNodeId(), meta("""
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
	public void add_nodeMetadataPathsPolicy_otherPath() {
		// GIVEN
		givenMetadata(WRITE_META_JSON);
		becomeWriteToken(WRITE_PATHS);

		// WHEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as("Metadata outside the policy paths denied")
			.isThrownBy(() -> biz.addSolarNodeMetadata(a.privateNodeId(),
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
	public void store_nodeMetadataPathsPolicy() {
		// GIVEN
		givenMetadata(WRITE_META_JSON);
		becomeWriteToken(WRITE_PATHS);

		// WHEN
		biz.storeSolarNodeMetadata(a.privateNodeId(), meta("{\"m\":{\"seen\":10}}"));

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
	public void store_nodeMetadataPathsPolicy_otherPath() {
		// GIVEN
		givenMetadata(WRITE_META_JSON);
		becomeWriteToken(WRITE_PATHS);

		// WHEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as("Metadata outside the policy paths denied")
			.isThrownBy(() -> biz.storeSolarNodeMetadata(a.privateNodeId(),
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
	public void remove_nodeMetadataPathsPolicy() {
		// GIVEN
		givenMetadata(WRITE_META_JSON);
		becomeWriteToken(WRITE_PATHS);

		// WHEN
		biz.removeSolarNodeMetadata(a.privateNodeId());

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
	public void remove_nodeMetadataPathsPolicy_allMetadata() {
		// GIVEN
		givenMetadata("{\"m\":{\"seen\":1}}");
		becomeWriteToken(WRITE_PATHS);

		// WHEN
		biz.removeSolarNodeMetadata(a.privateNodeId());

		// THEN
		// @formatter:off
		then(savedMetadata())
			.as("Metadata is deleted when the policy allows all of it")
			.isEmpty()
			;
		// @formatter:on
	}

}
