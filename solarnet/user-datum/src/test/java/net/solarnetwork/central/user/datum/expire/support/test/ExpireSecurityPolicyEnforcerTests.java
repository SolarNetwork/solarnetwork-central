/* ==================================================================
 * ExpireSecurityPolicyEnforcerTests.java - 27/12/2026 2:40:00 pm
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

package net.solarnetwork.central.user.datum.expire.support.test;

import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenExceptionOfType;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import net.solarnetwork.central.datum.domain.DatumFilterCommand;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.AuthorizationException.Reason;
import net.solarnetwork.central.user.datum.expire.domain.ExpireUserDataConfiguration;
import net.solarnetwork.central.user.datum.expire.support.ExpireSecurityPolicyEnforcer;
import net.solarnetwork.domain.BasicSecurityPolicy;
import net.solarnetwork.domain.SecurityPolicy;
import net.solarnetwork.domain.datum.Aggregation;

/**
 * Test cases for the {@link ExpireSecurityPolicyEnforcer} class.
 *
 * @author matt
 * @version 1.0
 */
public class ExpireSecurityPolicyEnforcerTests {

	private static final Long NODE_ID = 1L;
	private static final Long OTHER_NODE_ID = 2L;
	private static final Long NON_POLICY_NODE_ID = 3L;

	private static ExpireSecurityPolicyEnforcer enforcer(SecurityPolicy policy) {
		return new ExpireSecurityPolicyEnforcer(policy, randomString());
	}

	private static SecurityPolicy nodePolicy(Long... nodeIds) {
		return BasicSecurityPolicy.builder().withNodeIds(Set.of(nodeIds)).build();
	}

	private static SecurityPolicy sourcePolicy(String... sourceIds) {
		return BasicSecurityPolicy.builder().withSourceIds(Set.of(sourceIds)).build();
	}

	private static ExpireUserDataConfiguration config() {
		return new ExpireUserDataConfiguration(randomLong(), randomLong(), Instant.now(), randomString(),
				randomString());
	}

	private static ExpireUserDataConfiguration config(Long[] nodeIds, String[] sourceIds) {
		final DatumFilterCommand filter = new DatumFilterCommand();
		filter.setNodeIds(nodeIds);
		filter.setSourceIds(sourceIds);
		final ExpireUserDataConfiguration config = config();
		config.setFilter(filter);
		return config;
	}

	private static void thenAllowed(ExpireSecurityPolicyEnforcer enforcer,
			ExpireUserDataConfiguration config) {
		// @formatter:off
		then(enforcer.restrict(config))
			.as("Allowed as it is")
			.isSameAs(config)
			;
		then(enforcer.allows(config))
			.as("Allowed")
			.isTrue()
			;
		// @formatter:on
		enforcer.requireAllowed(config);
	}

	private static void thenNotAllowed(ExpireSecurityPolicyEnforcer enforcer,
			ExpireUserDataConfiguration config) {
		// @formatter:off
		then(enforcer.allows(config))
			.as("Not allowed as it is")
			.isFalse()
			;
		thenExceptionOfType(AuthorizationException.class)
			.as("Access denied when required to be allowed as it is")
			.isThrownBy(() -> enforcer.requireAllowed(config))
			.returns(Reason.ACCESS_DENIED, from(AuthorizationException::getReason))
			.returns(config.getId(), from(AuthorizationException::getId))
			;
		// @formatter:on
	}

	private static void thenDenied(ExpireSecurityPolicyEnforcer enforcer,
			ExpireUserDataConfiguration config) {
		thenNotAllowed(enforcer, config);
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as("Access denied when nothing is allowed")
			.isThrownBy(() -> enforcer.restrict(config))
			.returns(Reason.ACCESS_DENIED, from(AuthorizationException::getReason))
			;
		// @formatter:on
	}

	@Test
	public void noPolicy() {
		thenAllowed(enforcer(null), config());
		thenAllowed(enforcer(null), config(new Long[] { NODE_ID }, new String[] { "/**" }));
	}

	@Test
	public void policyWithoutNodesOrSources() {
		thenAllowed(
				enforcer(BasicSecurityPolicy.builder().withNodeMetadataPaths(Set.of("/m/foo")).build()),
				config());
	}

	@Test
	public void noFilter_restrictedToPolicy() {
		// GIVEN
		final var enforcer = enforcer(BasicSecurityPolicy.builder().withNodeIds(Set.of(NODE_ID))
				.withSourceIds(Set.of("/a/**")).build());
		final var config = config();

		// THEN
		thenNotAllowed(enforcer, config);
		// @formatter:off
		then(enforcer.restrict(config).getFilter())
			.as("Policy nodes used")
			.returns(new Long[] { NODE_ID }, from(DatumFilterCommand::getNodeIds))
			.as("Policy sources used")
			.returns(new String[] { "/a/**" }, from(DatumFilterCommand::getSourceIds))
			;
		// @formatter:on
	}

	@Test
	public void restrictedCopy_keepsOtherProperties() {
		// GIVEN
		final var config = config(new Long[] { NODE_ID, NON_POLICY_NODE_ID }, new String[] { "/a" });
		config.getFilter().setAggregate(Aggregation.Day);
		config.setFilter(config.getFilter());
		config.setServiceProps(Map.of("foo", "bar"));
		config.setActive(true);
		config.setExpireDays(123);
		config.setTokenId(randomString());

		// WHEN
		final var result = enforcer(nodePolicy(NODE_ID, OTHER_NODE_ID)).restrict(config);

		// THEN
		// @formatter:off
		then(result)
			.as("Copy returned, so the original is not changed")
			.isNotSameAs(config)
			.returns(config.getId(), from(ExpireUserDataConfiguration::getId))
			.returns(config.getUserId(), from(ExpireUserDataConfiguration::getUserId))
			.returns(config.getCreated(), from(ExpireUserDataConfiguration::getCreated))
			.returns(config.getName(), from(ExpireUserDataConfiguration::getName))
			.returns(config.getServiceIdentifier(), from(ExpireUserDataConfiguration::getServiceIdentifier))
			.returns(Map.of("foo", "bar"), from(ExpireUserDataConfiguration::getServiceProps))
			.returns(true, from(ExpireUserDataConfiguration::isActive))
			.returns(123, from(ExpireUserDataConfiguration::getExpireDays))
			.returns(config.getTokenId(), from(ExpireUserDataConfiguration::getTokenId))
			.extracting(ExpireUserDataConfiguration::getFilter)
			.as("Only the policy node remains")
			.returns(new Long[] { NODE_ID }, from(DatumFilterCommand::getNodeIds))
			.as("Sources not changed")
			.returns(new String[] { "/a" }, from(DatumFilterCommand::getSourceIds))
			.as("Aggregation not changed")
			.returns(Aggregation.Day, from(DatumFilterCommand::getAggregation))
			;
		then(config.getFilter().getNodeIds())
			.as("Original not changed")
			.containsExactly(NODE_ID, NON_POLICY_NODE_ID)
			;
		// @formatter:on
	}

	@Test
	public void nodes() {
		final var enforcer = enforcer(nodePolicy(NODE_ID, OTHER_NODE_ID));
		thenAllowed(enforcer, config(new Long[] { NODE_ID }, null));
		thenAllowed(enforcer, config(new Long[] { OTHER_NODE_ID, NODE_ID }, null));
		thenNotAllowed(enforcer, config(new Long[] { NODE_ID, NON_POLICY_NODE_ID }, null));
		thenNotAllowed(enforcer, config(null, new String[] { "/a" }));
		thenDenied(enforcer, config(new Long[] { NON_POLICY_NODE_ID }, null));
	}

	@Test
	public void repeatedAndNullValues_allowed() {
		final var enforcer = enforcer(BasicSecurityPolicy.builder().withNodeIds(Set.of(NODE_ID))
				.withSourceIds(Set.of("/a")).build());
		thenAllowed(enforcer,
				config(new Long[] { NODE_ID, null, NODE_ID }, new String[] { "/a", null, "/a" }));
	}

	@Test
	public void emptyValues_matchNothing_notChanged() {
		// an empty list matches nothing, so must not become the policy's nodes or sources
		thenAllowed(enforcer(nodePolicy(NODE_ID)), config(new Long[0], null));
		thenAllowed(enforcer(nodePolicy(NODE_ID)), config(new Long[] { null }, null));
		thenAllowed(enforcer(sourcePolicy("/a")), config(null, new String[0]));
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			/a/b     | /a/b     | true
			/a/*     | /a/b     | true
			/a/*     | /a/*     | true
			/a/**    | /a/*     | true
			/a/**    | /a/b/c?  | true
			/a/b     | /a/c     | false
			/a/b     | /a/*     | false
			/a/*     | /a/**    | false
			/a/*     | /**      | false
			/a/*     | /A/b     | true
			/a/b     | /A/B     | true
			/a/*     | /a/b/c   | false
			""")
	public void sources(String policySourceId, String sourceId, boolean allowed) {
		final var enforcer = enforcer(sourcePolicy(policySourceId));
		final var config = config(null, new String[] { sourceId });
		if ( allowed ) {
			thenAllowed(enforcer, config);
		} else {
			thenNotAllowed(enforcer, config);
		}
	}

	@Test
	public void sourcePatternWiderThanPolicy() {
		// too wide for the policy pattern, so nothing remains
		thenDenied(enforcer(sourcePolicy("/a/*")), config(null, new String[] { "/a/**" }));

		// matches a source of the policy, so only that remains
		// @formatter:off
		then(enforcer(sourcePolicy("/a/b")).restrict(config(null, new String[] { "/a/*" })).getFilter())
			.returns(new String[] { "/a/b" }, from(DatumFilterCommand::getSourceIds))
			;
		// @formatter:on
	}

	@Test
	public void sources_controlCharacter_denied() {
		// the database removes U+0001 from patterns, turning this into /a/**
		thenDenied(enforcer(sourcePolicy("/a/*")), config(null, new String[] { "/a/*\u0001*" }));
	}

	@Test
	public void invalidFilter_denied() {
		// GIVEN
		final var config = config();
		config.setFilterJson("{\"nodeIds\":\"not a node ID\"}");

		// THEN
		thenDenied(enforcer(nodePolicy(NODE_ID)), config);
	}

}
