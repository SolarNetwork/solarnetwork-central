/* ==================================================================
 * SecurityPolicyEnforcerTests.java - 11/10/2016 9:04:26 AM
 * 
 * Copyright 2007-2016 SolarNetwork.net Dev Team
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

import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenExceptionOfType;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.arrayContaining;
import static org.hamcrest.Matchers.is;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.util.AntPathMatcher;
import net.solarnetwork.central.domain.NodeMetadata;
import net.solarnetwork.central.domain.SolarNodeMetadata;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.AuthorizationException.Reason;
import net.solarnetwork.central.security.SecurityPolicyEnforcer;
import net.solarnetwork.central.security.SecurityPolicyMetadataType;
import net.solarnetwork.central.support.NodeMetadataSerializer;
import net.solarnetwork.domain.BasicSecurityPolicy;
import net.solarnetwork.domain.SecurityPolicy;
import net.solarnetwork.domain.datum.Aggregation;
import net.solarnetwork.domain.datum.GeneralDatumMetadata;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.module.SimpleModule;

/**
 * Test cases for the {@link SecurityPolicyEnforcer} class.
 * 
 * @author matt
 * @version 2.5
 */
public class SecurityPolicyEnforcerTests {

	private static final String TEST_SOURCE_ID = "Main";
	private static final String TEST_SOURCE_ID2 = "Main2";
	private static final Long TEST_NODE_ID = 1L;
	private static final Long TEST_NODE_ID2 = 2L;

	public static interface GeneralNodeDatumFilter {

		Long getNodeId();

		Long[] getNodeIds();

		String getSourceId();

		String[] getSourceIds();

		GeneralDatumMetadata getMetadata();

		/**
		 * A property derived from the node IDs, like the object IDs of a datum
		 * criteria.
		 *
		 * @return the node IDs
		 */
		default Long[] getObjectIds() {
			return getNodeIds();
		}

		/**
		 * A test derived from the node IDs.
		 *
		 * @return {@literal true} if any node ID available
		 */
		default boolean hasNodeCriteria() {
			Long[] ids = getNodeIds();
			return (ids != null && ids.length > 0);
		}
	}

	public static interface AggregateGeneralNodeDatumFilter extends GeneralNodeDatumFilter {

		Aggregation getAggregation();
	}

	private static final class DatumFilterCommand
			implements GeneralNodeDatumFilter, AggregateGeneralNodeDatumFilter {

		private Long[] nodeIds;
		private String[] sourceIds;
		private Aggregation aggregation;
		private GeneralDatumMetadata metadata;

		@Override
		public Long getNodeId() {
			return (nodeIds != null && nodeIds.length > 0 ? nodeIds[0] : null);
		}

		@Override
		public Long[] getNodeIds() {
			return nodeIds;
		}

		public void setNodeIds(Long[] nodeIds) {
			this.nodeIds = nodeIds;
		}

		@Override
		public String getSourceId() {
			return (sourceIds != null && sourceIds.length > 0 ? sourceIds[0] : null);
		}

		@Override
		public String[] getSourceIds() {
			return sourceIds;
		}

		public void setSourceIds(String[] sourceIds) {
			this.sourceIds = sourceIds;
		}

		@Override
		public Aggregation getAggregation() {
			return aggregation;
		}

		public void setAggregation(Aggregation aggregation) {
			this.aggregation = aggregation;
		}

		@Override
		public GeneralDatumMetadata getMetadata() {
			return metadata;
		}

		@SuppressWarnings("unused")
		public void setMetadata(GeneralDatumMetadata metadata) {
			this.metadata = metadata;
		}

	}

	@Test
	public void fillInPolicySourceId() {
		String[] policySourceIds = new String[] { TEST_SOURCE_ID };
		BasicSecurityPolicy policy = new BasicSecurityPolicy.Builder()
				.withSourceIds(new HashSet<String>(Arrays.asList(policySourceIds))).build();
		DatumFilterCommand cmd = new DatumFilterCommand();
		SecurityPolicyEnforcer enforcer = new SecurityPolicyEnforcer(policy, "Tester", cmd);
		GeneralNodeDatumFilter filter = SecurityPolicyEnforcer.createSecurityPolicyProxy(enforcer);
		then(filter.getSourceId()).as("Filled in source ID").isEqualTo(TEST_SOURCE_ID);
	}

	@Test
	public void fillInPolicySourceIdFromMulti() {
		String[] policySourceIds = new String[] { TEST_SOURCE_ID, TEST_SOURCE_ID2 };
		BasicSecurityPolicy policy = new BasicSecurityPolicy.Builder()
				.withSourceIds(new LinkedHashSet<String>(Arrays.asList(policySourceIds))).build();
		DatumFilterCommand cmd = new DatumFilterCommand();
		SecurityPolicyEnforcer enforcer = new SecurityPolicyEnforcer(policy, "Tester", cmd);
		GeneralNodeDatumFilter filter = SecurityPolicyEnforcer.createSecurityPolicyProxy(enforcer);
		then(filter.getSourceId()).as("Filled in source ID").isEqualTo(TEST_SOURCE_ID);
	}

	@Test
	public void fillInPolicySourceIdsSingle() {
		String[] policySourceIds = new String[] { TEST_SOURCE_ID };
		BasicSecurityPolicy policy = new BasicSecurityPolicy.Builder()
				.withSourceIds(new HashSet<String>(Arrays.asList(policySourceIds))).build();
		DatumFilterCommand cmd = new DatumFilterCommand();
		SecurityPolicyEnforcer enforcer = new SecurityPolicyEnforcer(policy, "Tester", cmd);
		GeneralNodeDatumFilter filter = SecurityPolicyEnforcer.createSecurityPolicyProxy(enforcer);
		then(filter.getSourceIds()).as("Filled in source IDs").isEqualTo(policySourceIds);
	}

	@Test
	public void fillInPolicySourceIdsMulti() {
		String[] policySourceIds = new String[] { TEST_SOURCE_ID, TEST_SOURCE_ID2 };
		BasicSecurityPolicy policy = new BasicSecurityPolicy.Builder()
				.withSourceIds(new LinkedHashSet<String>(Arrays.asList(policySourceIds))).build();
		DatumFilterCommand cmd = new DatumFilterCommand();
		SecurityPolicyEnforcer enforcer = new SecurityPolicyEnforcer(policy, "Tester", cmd);
		GeneralNodeDatumFilter filter = SecurityPolicyEnforcer.createSecurityPolicyProxy(enforcer);
		then(filter.getSourceIds()).as("Filled in source IDs").isEqualTo(policySourceIds);
	}

	@Test
	public void restrictToPolicySourceIdsSingle() {
		String[] policySourceIds = new String[] { TEST_SOURCE_ID };
		BasicSecurityPolicy policy = new BasicSecurityPolicy.Builder()
				.withSourceIds(new HashSet<String>(Arrays.asList(policySourceIds))).build();
		DatumFilterCommand cmd = new DatumFilterCommand();
		cmd.setSourceIds(new String[] { TEST_SOURCE_ID, "Other" });
		SecurityPolicyEnforcer enforcer = new SecurityPolicyEnforcer(policy, "Tester", cmd);
		GeneralNodeDatumFilter filter = SecurityPolicyEnforcer.createSecurityPolicyProxy(enforcer);
		then(filter.getSourceIds()).as("Restricted source IDs").isEqualTo(policySourceIds);
	}

	@Test
	public void restrictToPolicySourceIdsMulti() {
		String[] policySourceIds = new String[] { TEST_SOURCE_ID, TEST_SOURCE_ID2 };
		BasicSecurityPolicy policy = new BasicSecurityPolicy.Builder()
				.withSourceIds(new LinkedHashSet<String>(Arrays.asList(policySourceIds))).build();
		DatumFilterCommand cmd = new DatumFilterCommand();
		cmd.setSourceIds(new String[] { TEST_SOURCE_ID, TEST_SOURCE_ID2, "Other", "Other2" });
		SecurityPolicyEnforcer enforcer = new SecurityPolicyEnforcer(policy, "Tester", cmd);
		GeneralNodeDatumFilter filter = SecurityPolicyEnforcer.createSecurityPolicyProxy(enforcer);
		then(filter.getSourceIds()).as("Restricted source IDs").isEqualTo(policySourceIds);
	}

	@Test
	public void denyFromPolicySourceIds() {
		String[] policySourceIds = new String[] { TEST_SOURCE_ID };
		BasicSecurityPolicy policy = new BasicSecurityPolicy.Builder()
				.withSourceIds(new HashSet<String>(Arrays.asList(policySourceIds))).build();
		DatumFilterCommand cmd = new DatumFilterCommand();
		cmd.setSourceIds(new String[] { "Other" });
		SecurityPolicyEnforcer enforcer = new SecurityPolicyEnforcer(policy, "Tester", cmd,
				new AntPathMatcher());
		GeneralNodeDatumFilter filter = SecurityPolicyEnforcer.createSecurityPolicyProxy(enforcer);
		thenExceptionOfType(AuthorizationException.class).isThrownBy(() -> filter.getSourceIds());
	}

	private static final String TEST_SOURCE_PAT_ONELEVEL = "/Main/*";
	private static final String TEST_SOURCE_PAT_MULTILEVEL = "/Main2/**";
	private static final String TEST_SOURCE_PAT_MULTILEVEL_MIDDLE = "/Main2/**/Meter";
	private static final String TEST_SOURCE_ID_ONELEVEL = "/Main/1";
	private static final String TEST_SOURCE_ID_MULTILEVEL = "/Main2/One/Two";

	private static SecurityPolicyEnforcer patternEnforcer(SecurityPolicy policy) {
		return patternEnforcer(policy, null);
	}

	private static SecurityPolicyEnforcer patternEnforcer(SecurityPolicy policy, Object delegate) {
		return new SecurityPolicyEnforcer(policy, "Tester", delegate, new AntPathMatcher());
	}

	@Test
	public void verifySourceIdsWithPathMatcher() {
		String[] policySourceIds = new String[] { TEST_SOURCE_PAT_ONELEVEL, TEST_SOURCE_PAT_MULTILEVEL };
		BasicSecurityPolicy policy = new BasicSecurityPolicy.Builder()
				.withSourceIds(new LinkedHashSet<String>(Arrays.asList(policySourceIds))).build();
		SecurityPolicyEnforcer enforcer = patternEnforcer(policy);
		String[] result = enforcer.verifySourceIds(new String[] { TEST_SOURCE_ID_ONELEVEL });
		then(result).as("Verify source IDs").containsExactly(TEST_SOURCE_ID_ONELEVEL);
	}

	@Test
	public void verifySourceIdsWithPathMatcher_noPathRoot() {
		String[] policySourceIds = new String[] { TEST_SOURCE_PAT_ONELEVEL, TEST_SOURCE_PAT_MULTILEVEL };
		BasicSecurityPolicy policy = new BasicSecurityPolicy.Builder()
				.withSourceIds(new LinkedHashSet<String>(Arrays.asList(policySourceIds))).build();
		SecurityPolicyEnforcer enforcer = patternEnforcer(policy);
		thenExceptionOfType(AuthorizationException.class)
				.isThrownBy(() -> enforcer.verifySourceIds(new String[] { "Main/1" }));
	}

	@Test
	public void verifySourceIdsWithPathMatcherRestricted() {
		String[] policySourceIds = new String[] { TEST_SOURCE_PAT_ONELEVEL, TEST_SOURCE_PAT_MULTILEVEL };
		BasicSecurityPolicy policy = new BasicSecurityPolicy.Builder()
				.withSourceIds(new LinkedHashSet<String>(Arrays.asList(policySourceIds))).build();
		SecurityPolicyEnforcer enforcer = patternEnforcer(policy);
		String[] result = enforcer.verifySourceIds(
				new String[] { TEST_SOURCE_ID_ONELEVEL, TEST_SOURCE_ID_MULTILEVEL, "/some/other" });
		then(result).as("Restricted source IDs").containsExactly(TEST_SOURCE_ID_ONELEVEL,
				TEST_SOURCE_ID_MULTILEVEL);
	}

	@Test
	public void verifySourceIdsWithPathMatcherDenied() {
		String[] policySourceIds = new String[] { TEST_SOURCE_PAT_ONELEVEL, TEST_SOURCE_PAT_MULTILEVEL };
		BasicSecurityPolicy policy = new BasicSecurityPolicy.Builder()
				.withSourceIds(new LinkedHashSet<String>(Arrays.asList(policySourceIds))).build();
		SecurityPolicyEnforcer enforcer = patternEnforcer(policy);
		thenExceptionOfType(AuthorizationException.class).isThrownBy(
				() -> enforcer.verifySourceIds(new String[] { "/not/accepted", "/some/other" }));
	}

	@Test
	public void verifySourceIdsWithPathMatcherMiddle() {
		String[] policySourceIds = new String[] { TEST_SOURCE_PAT_MULTILEVEL_MIDDLE };
		BasicSecurityPolicy policy = new BasicSecurityPolicy.Builder()
				.withSourceIds(new LinkedHashSet<String>(Arrays.asList(policySourceIds))).build();
		SecurityPolicyEnforcer enforcer = patternEnforcer(policy);
		String[] inputSourceIds = new String[] { "/Main2/foo/bar/bam/Meter", "/Main2/Meter" };
		String[] result = enforcer.verifySourceIds(inputSourceIds);
		then(result).as("Restricted source IDs").isEqualTo(inputSourceIds);
	}

	@Test
	public void verifySourceIdsWithPathMatcherMixedPatterns() {
		String[] policySourceIds = new String[] { "/A/BC/1", "/A/bc/*", "/A/bc/1/*" };
		BasicSecurityPolicy policy = new BasicSecurityPolicy.Builder()
				.withSourceIds(new LinkedHashSet<String>(Arrays.asList(policySourceIds))).build();
		SecurityPolicyEnforcer enforcer = patternEnforcer(policy);
		String[] inputSourceIds = new String[] { "/A/BC/1" };
		String[] result = enforcer.verifySourceIds(inputSourceIds);
		then(result).as("Restricted source IDs").isEqualTo(inputSourceIds);
	}

	@Test
	public void verifySourceIdsWithPatternPrefix() {
		// GIVEN
		final var policySourceIds = new String[] { "/A/B/C/1", "/A/B/C/**", "/D/E/F/**" };
		final var policy = new BasicSecurityPolicy.Builder()
				.withSourceIds(new LinkedHashSet<String>(Arrays.asList(policySourceIds))).build();
		final SecurityPolicyEnforcer enforcer = patternEnforcer(policy);

		// WHEN
		final var exactPathPattern = new String[] { "/A/B/C/**" };
		final var moreSpecificPathPattern = new String[] { "/A/B/C/D/**" };
		final var moreSpecificPathPatternSegment = new String[] { "/A/B/C/*" };
		final var moreSpecificPathPatternCharacter = new String[] { "/A/B/C/?" };
		final var moreSpecificPathId = new String[] { "/A/B/C/D/1" };
		final var moreSpecificPathIdWithPattern = new String[] { "/A/B/C/D/1", "/A/B/C/E/**" };
		final var moreSpecificPathIdWithOverlappingPattern = new String[] { "/A/B/C/1", "/A/B/C/**" };

		final var lessSpecificPathPatternMatchingSpecificId = new String[] { "/A/B/**" };
		final var lessSpecificPathPattern = new String[] { "/D/E/**" };

		// THEN
		// @formatter:off
		then(enforcer.verifySourceIds(exactPathPattern))
			.as("Policy pattern prefix allows exact path pattern")
			.isEqualTo(exactPathPattern)
			;

		then(enforcer.verifySourceIds(moreSpecificPathPattern))
			.as("Policy pattern prefix allows more specific path pattern")
			.isEqualTo(moreSpecificPathPattern)
			;

		then(enforcer.verifySourceIds(moreSpecificPathPatternSegment))
			.as("Policy pattern prefix allows more specific path pattern (segment only)")
			.isEqualTo(moreSpecificPathPatternSegment)
			;

		then(enforcer.verifySourceIds(moreSpecificPathPatternCharacter))
			.as("Policy pattern prefix allows more specific path pattern (character only)")
			.isEqualTo(moreSpecificPathPatternCharacter)
			;
	
		then(enforcer.verifySourceIds(moreSpecificPathId))
			.as("Policy pattern prefix allows more specific path ID")
			.isEqualTo(moreSpecificPathId)
			;
		
		then(enforcer.verifySourceIds(moreSpecificPathIdWithPattern))
			.as("Policy pattern prefix allows more specific path ID and pattern")
			.isEqualTo(moreSpecificPathIdWithPattern)
			;
		
		then(enforcer.verifySourceIds(moreSpecificPathIdWithOverlappingPattern))
			.as("Policy pattern prefix allows more specific path ID and overlapping pattern")
			.isEqualTo(moreSpecificPathIdWithOverlappingPattern)
			;
		
		then(enforcer.verifySourceIds(lessSpecificPathPatternMatchingSpecificId))
			.as("Policy ID matching less specific path pattern mapped to policy ID")
			.isEqualTo(new String[] { "/A/B/C/1" })
			;
		
		thenExceptionOfType(AuthorizationException.class)
			.isThrownBy(() -> enforcer.verifySourceIds(lessSpecificPathPattern))
			;
		// @formatter:on
	}

	private static SecurityPolicyEnforcer sourceEnforcer(String... policySourceIds) {
		return patternEnforcer(new BasicSecurityPolicy.Builder()
				.withSourceIds(new LinkedHashSet<String>(Arrays.asList(policySourceIds))).build());
	}

	/**
	 * Verify a source ID pattern is denied when it can match a source ID the
	 * policy does not allow.
	 *
	 * @param policySourceId
	 *        the policy source ID pattern
	 * @param sourceId
	 *        the requested source ID pattern
	 * @param otherSourceId
	 *        a source ID that matches the requested pattern, but not the policy
	 * @since 2.5
	 */
	@ParameterizedTest
	@CsvSource(textBlock = """
			/A/*,       /A/**,     /A/B/1
			/A/B/*,     /A/B/**,   /A/B/C/1
			/A/*/1,     /A/**,     /A/B/2
			/A/*/1,     /A/**/1,   /A/B/C/1
			/A/*/**,    /A/**,     /A
			/A/**/1,    /A/B/*,    /A/B/2
			/A/**/B/*,  /A/B/**,   /A/B/C/1
			/A/?,       /A/*,      /A/11
			/A/m?,      /A/m*,     /A/m11
			/A/*/?,     /A/*/*,    /A/B/11
			*,          **,        A/1
			""")
	public void verifySourceIds_widerPattern_denied(String policySourceId, String sourceId,
			String otherSourceId) {
		// GIVEN
		final AntPathMatcher pathMatcher = new AntPathMatcher();
		final SecurityPolicyEnforcer enforcer = sourceEnforcer(policySourceId);

		// THEN
		// @formatter:off
		then(pathMatcher.match(sourceId, otherSourceId))
			.as("Requested pattern matches other source ID")
			.isTrue()
			;
		then(pathMatcher.match(policySourceId, otherSourceId))
			.as("Policy pattern does not match other source ID")
			.isFalse()
			;
		thenExceptionOfType(AuthorizationException.class)
			.as("Pattern that can match more than the policy denied")
			.isThrownBy(() -> enforcer.verifySourceIds(new String[] { sourceId }))
			.returns(Reason.ACCESS_DENIED, AuthorizationException::getReason)
			;
		// @formatter:on
	}

	/**
	 * Verify a source ID pattern is allowed when the policy allows every source
	 * ID it can match.
	 *
	 * @param policySourceId
	 *        the policy source ID pattern
	 * @param sourceId
	 *        the requested source ID pattern
	 * @since 2.5
	 */
	@ParameterizedTest
	@CsvSource(textBlock = """
			/A/**,      /A/*
			/A/**,      /A/**/1
			/A/**,      /A/B/**
			/A/*,       /A/?
			/A/*,       /A/m*
			/A/m*,      /A/m1*
			/A/m*,      /A/m?
			/A/m??,     /A/m1?
			/A/*/1,     /A/m*/1
			/A/**/1,    /A/*/1
			/A/**/1,    /A/B/**/1
			/A/*/**,    /A/B/**
			/A/*/**,    /A/**/1
			/A/**/*,    /A/B/**
			/**/*,      /A/**
			**,         A/*
			""")
	public void verifySourceIds_narrowerPattern_allowed(String policySourceId, String sourceId) {
		// GIVEN
		final SecurityPolicyEnforcer enforcer = sourceEnforcer(policySourceId);

		// WHEN
		final String[] result = enforcer.verifySourceIds(new String[] { sourceId });

		// THEN
		// @formatter:off
		then(result)
			.as("Pattern that matches only what the policy allows returned unchanged")
			.containsExactly(sourceId)
			;
		// @formatter:on
	}

	/**
	 * Verify a source ID pattern that can match more than the policy is
	 * removed, and replaced by the policy source IDs it matches.
	 *
	 * @since 2.5
	 */
	@Test
	public void verifySourceIds_widerPatternRemoved() {
		// GIVEN
		final SecurityPolicyEnforcer enforcer = sourceEnforcer("/A/1", "/B/1", "/A/*/2");

		// WHEN
		final String[] result = enforcer.verifySourceIds(new String[] { "/A/**", "/A/m*/2" });

		// THEN
		// @formatter:off
		then(result)
			.as("Wider pattern replaced by policy source ID, narrower pattern kept")
			.containsExactly("/A/m*/2", "/A/1")
			;
		// @formatter:on
	}

	/**
	 * Verify a policy source ID that matches a removed source ID pattern is
	 * filled in when an allowed pattern matches only what is below it.
	 *
	 * @since 2.5
	 */
	@Test
	public void verifySourceIds_widerPatternRemoved_parentSourceId() {
		// GIVEN
		final SecurityPolicyEnforcer enforcer = sourceEnforcer("/A", "/A/*");

		// WHEN
		final String[] result = enforcer.verifySourceIds(new String[] { "/A/**", "/A/*" });

		// THEN
		// @formatter:off
		then(result)
			.as("Policy source ID not matched by the allowed pattern filled in")
			.containsExactly("/A/*", "/A")
			;
		// @formatter:on
	}

	/**
	 * Verify a source ID with the control character the database removes from
	 * patterns is not allowed, because the database would match something else.
	 *
	 * @since 2.5
	 */
	@Test
	public void verifySourceIds_databaseControlCharacter_denied() {
		// GIVEN
		final SecurityPolicyEnforcer enforcer = sourceEnforcer("/A/*", "/A/B/1?");

		// THEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as("Pattern the database would use as /A/** denied")
			.isThrownBy(() -> enforcer.verifySourceIds(new String[] { "/A/*\u0001*" }))
			;
		then(enforcer.verifySourceIds(new String[] { "/A/B/1\u0001", "/A/B/1?" }))
			.as("Source ID the database would use as /A/B/1 removed")
			.containsExactly("/A/B/1?")
			;
		// @formatter:on
	}

	@Test
	public void fillInPolicyNodeId() {
		Long[] policyNodeIds = new Long[] { TEST_NODE_ID };
		BasicSecurityPolicy policy = new BasicSecurityPolicy.Builder()
				.withNodeIds(new HashSet<Long>(Arrays.asList(policyNodeIds))).build();
		DatumFilterCommand cmd = new DatumFilterCommand();
		SecurityPolicyEnforcer enforcer = new SecurityPolicyEnforcer(policy, "Tester", cmd);
		GeneralNodeDatumFilter filter = SecurityPolicyEnforcer.createSecurityPolicyProxy(enforcer);
		then(filter.getNodeId()).as("Filled in source ID").isEqualTo(TEST_NODE_ID);
	}

	@Test
	public void fillInPolicyNodeIdFromMulti() {
		Long[] policyNodeIds = new Long[] { TEST_NODE_ID, TEST_NODE_ID2 };
		BasicSecurityPolicy policy = new BasicSecurityPolicy.Builder()
				.withNodeIds(new LinkedHashSet<Long>(Arrays.asList(policyNodeIds))).build();
		DatumFilterCommand cmd = new DatumFilterCommand();
		SecurityPolicyEnforcer enforcer = new SecurityPolicyEnforcer(policy, "Tester", cmd);
		GeneralNodeDatumFilter filter = SecurityPolicyEnforcer.createSecurityPolicyProxy(enforcer);
		then(filter.getNodeId()).as("Filled in node ID").isEqualTo(TEST_NODE_ID);
	}

	@Test
	public void fillInPolicyNodeIdsSingle() {
		Long[] policyNodeIds = new Long[] { TEST_NODE_ID };
		BasicSecurityPolicy policy = new BasicSecurityPolicy.Builder()
				.withNodeIds(new HashSet<Long>(Arrays.asList(policyNodeIds))).build();
		DatumFilterCommand cmd = new DatumFilterCommand();
		SecurityPolicyEnforcer enforcer = new SecurityPolicyEnforcer(policy, "Tester", cmd);
		GeneralNodeDatumFilter filter = SecurityPolicyEnforcer.createSecurityPolicyProxy(enforcer);
		then(filter.getNodeIds()).as("Filled in node IDs").isEqualTo(policyNodeIds);
	}

	@Test
	public void fillInPolicyNodeIdsMulti() {
		Long[] policyNodeIds = new Long[] { TEST_NODE_ID, TEST_NODE_ID2 };
		BasicSecurityPolicy policy = new BasicSecurityPolicy.Builder()
				.withNodeIds(new LinkedHashSet<Long>(Arrays.asList(policyNodeIds))).build();
		DatumFilterCommand cmd = new DatumFilterCommand();
		SecurityPolicyEnforcer enforcer = new SecurityPolicyEnforcer(policy, "Tester", cmd);
		GeneralNodeDatumFilter filter = SecurityPolicyEnforcer.createSecurityPolicyProxy(enforcer);
		then(filter.getNodeIds()).as("Filled in node IDs").isEqualTo(policyNodeIds);
	}

	@Test
	public void restrictToPolicyNodeIdsSingle() {
		Long[] policyNodeIds = new Long[] { TEST_NODE_ID };
		BasicSecurityPolicy policy = new BasicSecurityPolicy.Builder()
				.withNodeIds(new HashSet<Long>(Arrays.asList(policyNodeIds))).build();
		DatumFilterCommand cmd = new DatumFilterCommand();
		cmd.setNodeIds(new Long[] { TEST_NODE_ID, -1L });
		SecurityPolicyEnforcer enforcer = new SecurityPolicyEnforcer(policy, "Tester", cmd);
		GeneralNodeDatumFilter filter = SecurityPolicyEnforcer.createSecurityPolicyProxy(enforcer);
		then(filter.getNodeIds()).as("Restricted node IDs").isEqualTo(policyNodeIds);
	}

	@Test
	public void restrictToPolicyNodeIdsMulti() {
		Long[] policyNodeIds = new Long[] { TEST_NODE_ID, TEST_NODE_ID2 };
		BasicSecurityPolicy policy = new BasicSecurityPolicy.Builder()
				.withNodeIds(new LinkedHashSet<Long>(Arrays.asList(policyNodeIds))).build();
		DatumFilterCommand cmd = new DatumFilterCommand();
		cmd.setNodeIds(new Long[] { TEST_NODE_ID, TEST_NODE_ID2, -1L, -2L });
		SecurityPolicyEnforcer enforcer = new SecurityPolicyEnforcer(policy, "Tester", cmd);
		GeneralNodeDatumFilter filter = SecurityPolicyEnforcer.createSecurityPolicyProxy(enforcer);
		then(filter.getNodeIds()).as("Restricted node IDs").isEqualTo(policyNodeIds);
	}

	@Test
	public void denyFromPolicyNodeIds() {
		Long[] policyNodeIds = new Long[] { TEST_NODE_ID };
		BasicSecurityPolicy policy = new BasicSecurityPolicy.Builder()
				.withNodeIds(new HashSet<Long>(Arrays.asList(policyNodeIds))).build();
		DatumFilterCommand cmd = new DatumFilterCommand();
		cmd.setNodeIds(new Long[] { -1L });
		SecurityPolicyEnforcer enforcer = new SecurityPolicyEnforcer(policy, "Tester", cmd);
		GeneralNodeDatumFilter filter = SecurityPolicyEnforcer.createSecurityPolicyProxy(enforcer);

		thenExceptionOfType(AuthorizationException.class).isThrownBy(() -> filter.getNodeIds());
	}

	private void rejectNegativeNodeId(Long nodeId) {
		if ( nodeId < 0 ) {
			throw new AuthorizationException(Reason.ACCESS_DENIED, nodeId);
		}
	}

	@Test
	public void allowNodeIdsWithValidator() {
		// GIVEN
		final BasicSecurityPolicy policy = new BasicSecurityPolicy.Builder()
				.withNodeIds(Set.of(TEST_NODE_ID, TEST_NODE_ID2, -1L)).build();

		// WHEN
		final DatumFilterCommand cmd = new DatumFilterCommand();
		cmd.setNodeIds(new Long[] { TEST_NODE_ID, TEST_NODE_ID2 });

		final SecurityPolicyEnforcer enforcer = new SecurityPolicyEnforcer(policy, "Tester", cmd, null,
				null, this::rejectNegativeNodeId, null);

		final GeneralNodeDatumFilter filter = SecurityPolicyEnforcer.createSecurityPolicyProxy(enforcer);

		// THEN
		// @formatter:off
		then(filter.getNodeIds())
			.as("Requested node IDs within policy and pass validation")
			.containsExactlyInAnyOrder(TEST_NODE_ID, TEST_NODE_ID2)
			;
		// @formatter:on
	}

	@Test
	public void restrictNodeIdsWithValidator() {
		// GIVEN
		final BasicSecurityPolicy policy = new BasicSecurityPolicy.Builder()
				.withNodeIds(Set.of(TEST_NODE_ID, TEST_NODE_ID2, -1L)).build();

		// WHEN
		final DatumFilterCommand cmd = new DatumFilterCommand();
		cmd.setNodeIds(new Long[] { TEST_NODE_ID, -1L });

		final SecurityPolicyEnforcer enforcer = new SecurityPolicyEnforcer(policy, "Tester", cmd, null,
				null, this::rejectNegativeNodeId, null);

		final GeneralNodeDatumFilter filter = SecurityPolicyEnforcer.createSecurityPolicyProxy(enforcer);

		// THEN
		// @formatter:off
		then(filter.getNodeIds())
			.as("Restricted node IDs to intersection of policy and validation")
			.containsExactlyInAnyOrder(TEST_NODE_ID)
			;
		// @formatter:on
	}

	@Test
	public void restrictNodeIdsWithValidatorEliminatesAllNodeIds() {
		// GIVEN
		BasicSecurityPolicy policy = new BasicSecurityPolicy.Builder()
				.withNodeIds(Set.of(TEST_NODE_ID, TEST_NODE_ID2, -1L)).build();

		// WHEN
		DatumFilterCommand cmd = new DatumFilterCommand();
		cmd.setNodeIds(new Long[] { -1L, 3L });
		SecurityPolicyEnforcer enforcer = new SecurityPolicyEnforcer(policy, "Tester", cmd, null, null,
				this::rejectNegativeNodeId, null);

		GeneralNodeDatumFilter filter = SecurityPolicyEnforcer.createSecurityPolicyProxy(enforcer);

		// THEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as("All node IDs are eliminated by policy or validation, causing auth exception")
			.isThrownBy(() -> filter.getNodeIds())
			;
		// @formatter:on
	}

	@Test
	public void fillInMinAggregation() {
		Aggregation min = Aggregation.Month;
		BasicSecurityPolicy policy = new BasicSecurityPolicy.Builder().withMinAggregation(min).build();
		DatumFilterCommand cmd = new DatumFilterCommand();
		SecurityPolicyEnforcer enforcer = new SecurityPolicyEnforcer(policy, "Tester", cmd);
		AggregateGeneralNodeDatumFilter filter = SecurityPolicyEnforcer
				.createSecurityPolicyProxy(enforcer);
		then(filter.getAggregation()).as("Filled in aggregation").isEqualTo(min);
	}

	@Test
	public void restrictToMinAggregation() {
		Aggregation min = Aggregation.Month;
		BasicSecurityPolicy policy = new BasicSecurityPolicy.Builder().withMinAggregation(min).build();
		DatumFilterCommand cmd = new DatumFilterCommand();
		cmd.setAggregation(Aggregation.Day);
		SecurityPolicyEnforcer enforcer = new SecurityPolicyEnforcer(policy, "Tester", cmd);
		AggregateGeneralNodeDatumFilter filter = SecurityPolicyEnforcer
				.createSecurityPolicyProxy(enforcer);
		then(filter.getAggregation()).as("Filled in aggregation").isEqualTo(min);
	}

	private static final String TEST_META_PAT_ONELEVEL = "/m/*";
	private static final String TEST_META_PAT_MULTILEVEL = "/pm/**";
	private static final String TEST_META_PAT_MULTILEVEL_MIDDLE = "/pm/**/bar";
	private static final String TEST_META_ONELEVEL = "/m/1";
	private static final String TEST_META_MULTILEVEL = "/pm/one/two";

	@Test
	public void verifyMetadataPaths() {
		String[] policyMetadataPaths = new String[] { TEST_META_PAT_ONELEVEL, TEST_META_PAT_MULTILEVEL };
		BasicSecurityPolicy policy = new BasicSecurityPolicy.Builder()
				.withNodeMetadataPaths(new LinkedHashSet<String>(Arrays.asList(policyMetadataPaths)))
				.build();
		SecurityPolicyEnforcer enforcer = new SecurityPolicyEnforcer(policy, "Tester", null,
				new AntPathMatcher(), SecurityPolicyMetadataType.Node);
		GeneralDatumMetadata meta = new GeneralDatumMetadata();
		meta.putInfoValue("1", "one");
		GeneralDatumMetadata result = enforcer.verifyMetadata(meta);
		then(result).as("Verify metadata paths").isSameAs(meta);
	}

	@Test
	public void verifyMetadataPathsDenied() {
		String[] policyMetadataPaths = new String[] { TEST_META_ONELEVEL, TEST_META_MULTILEVEL };
		BasicSecurityPolicy policy = new BasicSecurityPolicy.Builder()
				.withNodeMetadataPaths(new LinkedHashSet<String>(Arrays.asList(policyMetadataPaths)))
				.build();
		SecurityPolicyEnforcer enforcer = new SecurityPolicyEnforcer(policy, "Tester", null,
				new AntPathMatcher(), SecurityPolicyMetadataType.Node);
		GeneralDatumMetadata meta = new GeneralDatumMetadata();
		meta.putInfoValue("2", "two");
		thenExceptionOfType(AuthorizationException.class)
				.isThrownBy(() -> enforcer.verifyMetadata(meta));
	}

	@Test
	public void verifyMetadataPathsMiddle() {
		String[] metaPaths = new String[] { TEST_META_PAT_MULTILEVEL_MIDDLE };
		BasicSecurityPolicy policy = new BasicSecurityPolicy.Builder()
				.withNodeMetadataPaths(new LinkedHashSet<String>(Arrays.asList(metaPaths))).build();
		SecurityPolicyEnforcer enforcer = new SecurityPolicyEnforcer(policy, "Tester", null,
				new AntPathMatcher(), SecurityPolicyMetadataType.Node);
		GeneralDatumMetadata meta = new GeneralDatumMetadata();
		meta.putInfoValue("foo", "bar", "bam");
		meta.putInfoValue("meter", "yes");
		GeneralDatumMetadata result = enforcer.verifyMetadata(meta);

		GeneralDatumMetadata expected = new GeneralDatumMetadata(null, meta.getPropertyInfo());

		then(result).as("Restricted metadata").isEqualTo(expected);
	}

	@Test
	public void verifyMetadataPathsMixedPatterns() {
		String[] metaPaths = new String[] { "/pm/BC/1", "/pm/bc/*" };
		BasicSecurityPolicy policy = new BasicSecurityPolicy.Builder()
				.withNodeMetadataPaths(new LinkedHashSet<String>(Arrays.asList(metaPaths))).build();
		SecurityPolicyEnforcer enforcer = new SecurityPolicyEnforcer(policy, "Tester", null,
				new AntPathMatcher(), SecurityPolicyMetadataType.Node);
		GeneralDatumMetadata meta = new GeneralDatumMetadata();
		meta.putInfoValue("BC", "1", "one");
		meta.putInfoValue("BC", "2", "two");
		meta.putInfoValue("bc", "a", "A");
		meta.putInfoValue("bc", "b", "B");

		GeneralDatumMetadata result = enforcer.verifyMetadata(meta);

		GeneralDatumMetadata expected = new GeneralDatumMetadata();
		expected.putInfoValue("BC", "1", "one");
		expected.putInfoValue("bc", "a", "A");
		expected.putInfoValue("bc", "b", "B");

		then(result).as("Restricted metadata").isEqualTo(expected);
	}

	@Test
	public void verifyMetadataPathsDeepObject() {
		String[] metaPaths = new String[] { TEST_META_PAT_MULTILEVEL_MIDDLE };
		BasicSecurityPolicy policy = new BasicSecurityPolicy.Builder()
				.withNodeMetadataPaths(new LinkedHashSet<String>(Arrays.asList(metaPaths))).build();
		SecurityPolicyEnforcer enforcer = new SecurityPolicyEnforcer(policy, "Tester", null,
				new AntPathMatcher(), SecurityPolicyMetadataType.Node);

		Map<String, Object> nestedMap = Map.of("bar", (Object) "yes");

		GeneralDatumMetadata meta = new GeneralDatumMetadata();
		meta.putInfoValue("a", "1", nestedMap);
		meta.putInfoValue("b", "2", nestedMap);
		meta.putInfoValue("c", "bar", "yes");
		meta.putInfoValue("d", "foo", "no");

		GeneralDatumMetadata result = enforcer.verifyMetadata(meta);

		GeneralDatumMetadata expected = new GeneralDatumMetadata();
		expected.putInfoValue("a", "1", nestedMap);
		expected.putInfoValue("b", "2", nestedMap);
		expected.putInfoValue("c", "bar", "yes");

		then(result).as("Restricted metadata").isEqualTo(expected);
	}

	@Test
	public void denyFromPolicyNodeMetadataPaths() {
		String[] policyMetadataPaths = new String[] { TEST_META_ONELEVEL, TEST_META_MULTILEVEL };
		BasicSecurityPolicy policy = new BasicSecurityPolicy.Builder()
				.withNodeMetadataPaths(new LinkedHashSet<String>(Arrays.asList(policyMetadataPaths)))
				.build();
		GeneralDatumMetadata meta = new GeneralDatumMetadata();
		meta.putInfoValue("2", "two");

		SolarNodeMetadata src = new SolarNodeMetadata();
		src.setMeta(meta);
		SecurityPolicyEnforcer enforcer = new SecurityPolicyEnforcer(policy, "Tester", src,
				new AntPathMatcher(), SecurityPolicyMetadataType.Node);
		NodeMetadata match = SecurityPolicyEnforcer.createSecurityPolicyProxy(enforcer);

		thenExceptionOfType(AuthorizationException.class).isThrownBy(() -> match.getMetadata());
	}

	@Test
	public void restrictToPolicyNodeMetadataPaths() {
		String[] policyMetadataPaths = new String[] { TEST_META_PAT_MULTILEVEL_MIDDLE };
		BasicSecurityPolicy policy = new BasicSecurityPolicy.Builder()
				.withNodeMetadataPaths(new LinkedHashSet<String>(Arrays.asList(policyMetadataPaths)))
				.build();

		GeneralDatumMetadata meta = new GeneralDatumMetadata();
		meta.putInfoValue("foo", "bar", "bam");
		meta.putInfoValue("meter", "yes");

		GeneralDatumMetadata expected = new GeneralDatumMetadata(null, meta.getPropertyInfo());

		SolarNodeMetadata src = new SolarNodeMetadata();
		src.setMeta(meta);
		SecurityPolicyEnforcer enforcer = new SecurityPolicyEnforcer(policy, "Tester", src,
				new AntPathMatcher(), SecurityPolicyMetadataType.Node);
		NodeMetadata match = SecurityPolicyEnforcer.createSecurityPolicyProxy(enforcer);
		GeneralDatumMetadata result = match.getMetadata();
		then(result).as("Restricted metadata").isEqualTo(expected);
	}

	private ObjectMapper nodeMetadataObjectMapper() {
		SimpleModule mod = new SimpleModule("Test");
		mod.addSerializer(new NodeMetadataSerializer());
		return JsonMapper.builder().addModule(mod).build();
	}

	@Test
	public void restrictToPolicyNodeMetadataPathsJSON() throws Exception {
		String[] policyMetadataPaths = new String[] { TEST_META_PAT_MULTILEVEL_MIDDLE };
		BasicSecurityPolicy policy = new BasicSecurityPolicy.Builder()
				.withNodeMetadataPaths(new LinkedHashSet<String>(Arrays.asList(policyMetadataPaths)))
				.build();

		GeneralDatumMetadata meta = new GeneralDatumMetadata();
		meta.putInfoValue("foo", "bar", "bam");
		meta.putInfoValue("meter", "yes");

		SolarNodeMetadata src = new SolarNodeMetadata();
		src.setNodeId(1L);
		src.setMeta(meta);
		SecurityPolicyEnforcer enforcer = new SecurityPolicyEnforcer(policy, "Tester", src,
				new AntPathMatcher(), SecurityPolicyMetadataType.Node);
		NodeMetadata match = SecurityPolicyEnforcer.createSecurityPolicyProxy(enforcer);

		ObjectMapper mapper = nodeMetadataObjectMapper();
		String json = mapper.writeValueAsString(match);
		then(json).as("Restricted metadata JSON")
				.isEqualTo("{\"nodeId\":1,\"pm\":{\"foo\":{\"bar\":\"bam\"}}}");
	}

	private <T> T objectFromJSONResource(String resourceName, Class<T> objectClass) {
		ObjectMapper mapper = new ObjectMapper();
		return mapper.readValue(getClass().getResourceAsStream(resourceName), objectClass);
	}

	@Test
	public void restrictToM() throws Exception {
		GeneralDatumMetadata metadata = objectFromJSONResource("metadata-01.json",
				GeneralDatumMetadata.class);
		SolarNodeMetadata nodeMetadata = new SolarNodeMetadata();
		nodeMetadata.setMeta(metadata);

		BasicSecurityPolicy policy = new BasicSecurityPolicy.Builder()
				.withNodeMetadataPaths(new LinkedHashSet<String>(Arrays.asList("/m/*"))).build();
		SecurityPolicyEnforcer enforcer = new SecurityPolicyEnforcer(policy, "Tester", nodeMetadata,
				new AntPathMatcher(), SecurityPolicyMetadataType.Node);
		NodeMetadata proxy = SecurityPolicyEnforcer.createSecurityPolicyProxy(enforcer);

		ObjectMapper mapper = nodeMetadataObjectMapper();
		String json = mapper.writeValueAsString(proxy);
		then(json).as("Restricted metadata JSON")
				.isEqualTo("{\"m\":{\"building\":\"Warehouse\",\"room\":\"Office\"}}");
	}

	@Test
	public void restrictToNestedPM() throws Exception {
		GeneralDatumMetadata metadata = objectFromJSONResource("metadata-01.json",
				GeneralDatumMetadata.class);
		SolarNodeMetadata nodeMetadata = new SolarNodeMetadata();
		nodeMetadata.setMeta(metadata);

		BasicSecurityPolicy policy = new BasicSecurityPolicy.Builder()
				.withNodeMetadataPaths(new LinkedHashSet<String>(Arrays.asList("/pm/hours/*"))).build();
		SecurityPolicyEnforcer enforcer = new SecurityPolicyEnforcer(policy, "Tester", nodeMetadata,
				new AntPathMatcher(), SecurityPolicyMetadataType.Node);
		NodeMetadata proxy = SecurityPolicyEnforcer.createSecurityPolicyProxy(enforcer);

		ObjectMapper mapper = nodeMetadataObjectMapper();
		String json = mapper.writeValueAsString(proxy);
		then(json).as("Restricted metadata JSON")
				.isEqualTo("{\"pm\":{\"hours\":{\"M-F\":\"08:00-18:00\",\"Sa-Su\":\"10:00-14:00\"}}}");
	}

	@Test
	public void restrictToNestedNotMButPM() throws Exception {
		GeneralDatumMetadata metadata = objectFromJSONResource("metadata-01.json",
				GeneralDatumMetadata.class);
		SolarNodeMetadata nodeMetadata = new SolarNodeMetadata();
		nodeMetadata.setMeta(metadata);

		BasicSecurityPolicy policy = new BasicSecurityPolicy.Builder()
				.withNodeMetadataPaths(new LinkedHashSet<String>(Arrays.asList("/**/building/*")))
				.build();
		SecurityPolicyEnforcer enforcer = new SecurityPolicyEnforcer(policy, "Tester", nodeMetadata,
				new AntPathMatcher(), SecurityPolicyMetadataType.Node);
		NodeMetadata proxy = SecurityPolicyEnforcer.createSecurityPolicyProxy(enforcer);

		ObjectMapper mapper = nodeMetadataObjectMapper();
		String json = mapper.writeValueAsString(proxy);
		then(json).as("Restricted metadata JSON")
				.isEqualTo("{\"pm\":{\"building\":{\"floors\":3,\"employees\":48}}}");
	}

	@Test
	public void restrictToNestedMAndPM() throws Exception {
		GeneralDatumMetadata metadata = objectFromJSONResource("metadata-01.json",
				GeneralDatumMetadata.class);
		SolarNodeMetadata nodeMetadata = new SolarNodeMetadata();
		nodeMetadata.setMeta(metadata);

		BasicSecurityPolicy policy = new BasicSecurityPolicy.Builder()
				.withNodeMetadataPaths(new LinkedHashSet<String>(Arrays.asList("/**/building/**")))
				.build();
		SecurityPolicyEnforcer enforcer = new SecurityPolicyEnforcer(policy, "Tester", nodeMetadata,
				new AntPathMatcher(), SecurityPolicyMetadataType.Node);
		NodeMetadata proxy = SecurityPolicyEnforcer.createSecurityPolicyProxy(enforcer);

		ObjectMapper mapper = nodeMetadataObjectMapper();
		String json = mapper.writeValueAsString(proxy);
		then(json).as("Restricted metadata JSON").isEqualTo(
				"{\"m\":{\"building\":\"Warehouse\"},\"pm\":{\"building\":{\"floors\":3,\"employees\":48}}}");
	}

	@Test
	public void restrictToPolicySourceIds_fromPattern_single() {
		String[] policySourceIds = new String[] { TEST_SOURCE_ID };
		BasicSecurityPolicy policy = new BasicSecurityPolicy.Builder()
				.withSourceIds(new HashSet<String>(Arrays.asList(policySourceIds))).build();
		DatumFilterCommand cmd = new DatumFilterCommand();
		cmd.setSourceIds(new String[] { "*" });
		SecurityPolicyEnforcer enforcer = patternEnforcer(policy, cmd);
		GeneralNodeDatumFilter filter = SecurityPolicyEnforcer.createSecurityPolicyProxy(enforcer);
		assertThat("Resolved policy source that matches input pattern", filter.getSourceIds(),
				is(arrayContaining(TEST_SOURCE_ID)));
	}

	@Test
	public void restrictToPolicySourceIds_fromPattern_multi() {
		String[] policySourceIds = new String[] { TEST_SOURCE_ID, TEST_SOURCE_ID2 };
		BasicSecurityPolicy policy = new BasicSecurityPolicy.Builder()
				.withSourceIds(new LinkedHashSet<String>(Arrays.asList(policySourceIds))).build();
		DatumFilterCommand cmd = new DatumFilterCommand();
		cmd.setSourceIds(new String[] { "*" });
		SecurityPolicyEnforcer enforcer = patternEnforcer(policy, cmd);
		GeneralNodeDatumFilter filter = SecurityPolicyEnforcer.createSecurityPolicyProxy(enforcer);
		assertThat("Resolved policy sources that match input pattern", filter.getSourceIds(),
				is(arrayContaining(TEST_SOURCE_ID, TEST_SOURCE_ID2)));
	}

	@Test
	public void restrictToPolicySourceIds_fromPattern_multiSubset() {
		String[] policySourceIds = new String[] { "/a/a/1", "/a/a/2", "/a/a/a/1", "/a/b/1" };
		BasicSecurityPolicy policy = new BasicSecurityPolicy.Builder()
				.withSourceIds(new LinkedHashSet<String>(Arrays.asList(policySourceIds))).build();
		DatumFilterCommand cmd = new DatumFilterCommand();
		cmd.setSourceIds(new String[] { "/a/a/**" });
		SecurityPolicyEnforcer enforcer = patternEnforcer(policy, cmd);
		GeneralNodeDatumFilter filter = SecurityPolicyEnforcer.createSecurityPolicyProxy(enforcer);
		assertThat("Resolved subset of policy sources that match input pattern", filter.getSourceIds(),
				is(arrayContaining("/a/a/1", "/a/a/2", "/a/a/a/1")));
	}

	@Test
	public void restrictToPolicySourceIds_fromPattern_noMatch() {
		String[] policySourceIds = new String[] { TEST_SOURCE_ID };
		BasicSecurityPolicy policy = new BasicSecurityPolicy.Builder()
				.withSourceIds(new HashSet<String>(Arrays.asList(policySourceIds))).build();
		DatumFilterCommand cmd = new DatumFilterCommand();
		cmd.setSourceIds(new String[] { "/a/**" }); // pattern does not match any policy ID
		SecurityPolicyEnforcer enforcer = patternEnforcer(policy, cmd);
		GeneralNodeDatumFilter filter = SecurityPolicyEnforcer.createSecurityPolicyProxy(enforcer);

		thenExceptionOfType(AuthorizationException.class).isThrownBy(() -> filter.getSourceIds());
	}

	@Test
	public void restrictToPolicySourceIds_fromPattern_matchPattern() {
		String[] policySourceIds = new String[] { "/a/**", "/b/**" };
		BasicSecurityPolicy policy = new BasicSecurityPolicy.Builder()
				.withSourceIds(new LinkedHashSet<String>(Arrays.asList(policySourceIds))).build();
		DatumFilterCommand cmd = new DatumFilterCommand();
		cmd.setSourceIds(new String[] { "/a/**" }); // pattern exactly the same as in policy
		SecurityPolicyEnforcer enforcer = patternEnforcer(policy, cmd);
		GeneralNodeDatumFilter filter = SecurityPolicyEnforcer.createSecurityPolicyProxy(enforcer);
		assertThat("Source ID pattern that exactly matches policy pattern is allowed",
				filter.getSourceIds(), is(arrayContaining("/a/**")));
	}

	@Test
	public void restrictToPolicySourceIds_fromPattern_matchPatterns() {
		String[] policySourceIds = new String[] { "/a/**", "/b/**", "/c/**" };
		BasicSecurityPolicy policy = new BasicSecurityPolicy.Builder()
				.withSourceIds(new LinkedHashSet<String>(Arrays.asList(policySourceIds))).build();
		DatumFilterCommand cmd = new DatumFilterCommand();
		cmd.setSourceIds(new String[] { "/a/**", "/b/**" }); // pattern exactly the same as in policy
		SecurityPolicyEnforcer enforcer = patternEnforcer(policy, cmd);
		GeneralNodeDatumFilter filter = SecurityPolicyEnforcer.createSecurityPolicyProxy(enforcer);
		assertThat("Source ID patterns that exactly match policy patterns are allowed",
				filter.getSourceIds(), is(arrayContaining("/a/**", "/b/**")));
	}

	@Test
	public void restrictToPolicySourceIds_fromPattern_matchPatternsAndResolve() {
		String[] policySourceIds = new String[] { "/a/**", "/b/**", "/c/1", "/c/2" };
		BasicSecurityPolicy policy = new BasicSecurityPolicy.Builder()
				.withSourceIds(new LinkedHashSet<String>(Arrays.asList(policySourceIds))).build();
		DatumFilterCommand cmd = new DatumFilterCommand();
		cmd.setSourceIds(new String[] { "/a/**", "/c/**" }); // pattern exactly the same as in policy
		SecurityPolicyEnforcer enforcer = patternEnforcer(policy, cmd);
		GeneralNodeDatumFilter filter = SecurityPolicyEnforcer.createSecurityPolicyProxy(enforcer);
		assertThat("""
				Source ID pattern that exactly matches policy pattern is allowed \
				and resolve policy sources that match pattern
				""", filter.getSourceIds(), is(arrayContaining("/a/**", "/c/1", "/c/2")));
	}

	@Test
	public void restrictToPolicySourceIds_wikiExample_01() {
		String[] policySourceIds = new String[] { "b", "c", "d" };
		BasicSecurityPolicy policy = new BasicSecurityPolicy.Builder()
				.withSourceIds(new LinkedHashSet<String>(Arrays.asList(policySourceIds))).build();
		DatumFilterCommand cmd = new DatumFilterCommand();
		cmd.setSourceIds(new String[] { "a", "b", "c" });
		SecurityPolicyEnforcer enforcer = patternEnforcer(policy, cmd);
		GeneralNodeDatumFilter filter = SecurityPolicyEnforcer.createSecurityPolicyProxy(enforcer);
		assertThat("""
				`a` is removed because it is not in the policy
				""", filter.getSourceIds(), is(arrayContaining("b", "c")));
	}

	@Test
	public void restrictToPolicySourceIds_wikiExample_02() {
		String[] policySourceIds = new String[] { "a", "b" };
		BasicSecurityPolicy policy = new BasicSecurityPolicy.Builder()
				.withSourceIds(new LinkedHashSet<String>(Arrays.asList(policySourceIds))).build();
		DatumFilterCommand cmd = new DatumFilterCommand();
		cmd.setSourceIds(new String[] { "*" });
		SecurityPolicyEnforcer enforcer = patternEnforcer(policy, cmd);
		GeneralNodeDatumFilter filter = SecurityPolicyEnforcer.createSecurityPolicyProxy(enforcer);
		assertThat("""
				Source ID pattern resolves to matching policy IDs
				""", filter.getSourceIds(), is(arrayContaining("a", "b")));
	}

	@Test
	public void restrictToPolicySourceIds_wikiExample_03() {
		String[] policySourceIds = new String[] { "/a/1", "/a/2", "/b/1" };
		BasicSecurityPolicy policy = new BasicSecurityPolicy.Builder()
				.withSourceIds(new LinkedHashSet<String>(Arrays.asList(policySourceIds))).build();
		DatumFilterCommand cmd = new DatumFilterCommand();
		cmd.setSourceIds(new String[] { "/a/**" });
		SecurityPolicyEnforcer enforcer = patternEnforcer(policy, cmd);
		GeneralNodeDatumFilter filter = SecurityPolicyEnforcer.createSecurityPolicyProxy(enforcer);
		assertThat("""
				Source ID pattern resolves to matching policy IDs
				""", filter.getSourceIds(), is(arrayContaining("/a/1", "/a/2")));
	}

	@Test
	public void restrictToPolicySourceIds_wikiExample_04() {
		String[] policySourceIds = new String[] { "/a/1", "/a/2", "/b/**" };
		BasicSecurityPolicy policy = new BasicSecurityPolicy.Builder()
				.withSourceIds(new LinkedHashSet<String>(Arrays.asList(policySourceIds))).build();
		DatumFilterCommand cmd = new DatumFilterCommand();
		cmd.setSourceIds(new String[] { "/a/1", "/b/**" });
		SecurityPolicyEnforcer enforcer = patternEnforcer(policy, cmd);
		GeneralNodeDatumFilter filter = SecurityPolicyEnforcer.createSecurityPolicyProxy(enforcer);
		assertThat("""
				Exact matches (simple and pattern) are preserved
				""", filter.getSourceIds(), is(arrayContaining("/a/1", "/b/**")));
	}

	@Test
	public void restrictToPolicySourceIds_wikiExample_05() {
		String[] policySourceIds = new String[] { "/a/1", "/a/2", "/b/1", "/b/2" };
		BasicSecurityPolicy policy = new BasicSecurityPolicy.Builder()
				.withSourceIds(new LinkedHashSet<String>(Arrays.asList(policySourceIds))).build();
		DatumFilterCommand cmd = new DatumFilterCommand();
		cmd.setSourceIds(new String[] { "/a/1", "/b/**" });
		SecurityPolicyEnforcer enforcer = patternEnforcer(policy, cmd);
		GeneralNodeDatumFilter filter = SecurityPolicyEnforcer.createSecurityPolicyProxy(enforcer);
		assertThat("""
				Exact matches (simple and pattern) are preserved
				""", filter.getSourceIds(), is(arrayContaining("/a/1", "/b/1", "/b/2")));
	}

	/** A filter whose source IDs cannot be read. */
	public static final class ThrowingDatumFilter implements GeneralNodeDatumFilter {

		@Override
		public Long getNodeId() {
			return null;
		}

		@Override
		public Long[] getNodeIds() {
			return null;
		}

		@Override
		public String getSourceId() {
			throw new IllegalStateException("Source IDs not available.");
		}

		@Override
		public String[] getSourceIds() {
			throw new IllegalStateException("Source IDs not available.");
		}

		@Override
		public GeneralDatumMetadata getMetadata() {
			return null;
		}

	}

	@Test
	public void verify_errorReadingDelegate() {
		// GIVEN
		BasicSecurityPolicy policy = new BasicSecurityPolicy.Builder()
				.withSourceIds(Set.of(TEST_SOURCE_ID)).build();
		SecurityPolicyEnforcer enforcer = new SecurityPolicyEnforcer(policy, "Tester",
				new ThrowingDatumFilter());

		// THEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as("An error thrown while verifying a policy denies access")
			.isThrownBy(enforcer::verify)
			;
		// @formatter:on
	}

	@Test
	public void defaultMethod_restrictedToPolicyNodeIds() {
		// GIVEN
		BasicSecurityPolicy policy = new BasicSecurityPolicy.Builder().withNodeIds(Set.of(TEST_NODE_ID))
				.build();
		DatumFilterCommand cmd = new DatumFilterCommand();
		cmd.setNodeIds(new Long[] { TEST_NODE_ID, TEST_NODE_ID2 });
		SecurityPolicyEnforcer enforcer = new SecurityPolicyEnforcer(policy, "Tester", cmd);

		// WHEN
		GeneralNodeDatumFilter filter = SecurityPolicyEnforcer.createSecurityPolicyProxy(enforcer);

		// THEN
		// @formatter:off
		then(filter.getObjectIds())
			.as("Property derived from the node IDs is restricted to the policy node IDs")
			.containsExactly(TEST_NODE_ID)
			;
		// @formatter:on
	}

	@Test
	public void defaultMethod_filledInFromPolicyNodeIds() {
		// GIVEN
		BasicSecurityPolicy policy = new BasicSecurityPolicy.Builder().withNodeIds(Set.of(TEST_NODE_ID))
				.build();
		DatumFilterCommand cmd = new DatumFilterCommand();
		SecurityPolicyEnforcer enforcer = new SecurityPolicyEnforcer(policy, "Tester", cmd);

		// WHEN
		GeneralNodeDatumFilter filter = SecurityPolicyEnforcer.createSecurityPolicyProxy(enforcer);

		// THEN
		// @formatter:off
		then(filter.getObjectIds())
			.as("Property derived from the node IDs is filled in from the policy node IDs")
			.containsExactly(TEST_NODE_ID)
			;
		then(filter.hasNodeCriteria())
			.as("Test derived from the node IDs sees the policy node IDs")
			.isTrue()
			;
		// @formatter:on
	}

	/**
	 * Verify letter case is ignored when comparing source IDs to the policy.
	 *
	 * @param policySourceId
	 *        the policy source ID, or pattern
	 * @param sourceId
	 *        the requested source ID, or pattern
	 */
	@ParameterizedTest
	@CsvSource(textBlock = """
			/a/pwr/1,   /A/PWR/1
			/A/PWR/1,   /a/pwr/1
			/a/pwr/*,   /A/PWR/1
			/A/PWR/*,   /a/pwr/1
			/a/**,      /A/PWR/1
			/a/pwr/?,   /A/Pwr/1
			/a/pwr/*,   /A/PWR/*
			/a/**,      /A/PWR/*
			/a/p*,      /A/PW?
			""")
	public void verifySourceIds_letterCaseIgnored(String policySourceId, String sourceId) {
		// WHEN
		final String[] result = sourceEnforcer(policySourceId)
				.verifySourceIds(new String[] { sourceId });

		// THEN
		// @formatter:off
		then(result)
			.as("Allowed, and returned with the letter case requested")
			.containsExactly(sourceId)
			;
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource(textBlock = """
			/a/pwr/1,   /A/PWR/2
			/a/pwr/*,   /A/MET/1
			/a/pwr/*,   /A/PWR/1/2
			/a/pwr/*,   /A/PWR/**
			/a/pwr/*,   /A/*
			""")
	public void verifySourceIds_letterCaseIgnored_otherSource_denied(String policySourceId,
			String sourceId) {
		// GIVEN
		final SecurityPolicyEnforcer enforcer = sourceEnforcer(policySourceId);

		// THEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as("Source that differs by more than letter case denied")
			.isThrownBy(() -> enforcer.verifySourceIds(new String[] { sourceId }))
			;
		// @formatter:on
	}

	@Test
	public void verifySourceIds_letterCaseIgnored_widerPatternRemoved() {
		// GIVEN
		final SecurityPolicyEnforcer enforcer = sourceEnforcer("/a/pwr/1");

		// WHEN
		final String[] result = enforcer.verifySourceIds(new String[] { "/A/PWR/1", "/A/**" });

		// THEN
		// @formatter:off
		then(result)
			.as("Policy source ID filled in, as exact source IDs are queried with their letter case")
			.containsExactly("/A/PWR/1", "/a/pwr/1")
			;
		// @formatter:on
	}

	@Test
	public void verifyMetadataPaths_letterCaseMatters() {
		// GIVEN
		final GeneralDatumMetadata meta = new GeneralDatumMetadata();
		meta.putInfoValue("foo", "bar");
		final SecurityPolicyEnforcer enforcer = new SecurityPolicyEnforcer(
				new BasicSecurityPolicy.Builder().withNodeMetadataPaths(Collections.singleton("/m/FOO"))
						.build(),
				"Test", null, caseSensitivePathMatcher(), SecurityPolicyMetadataType.Node);

		// THEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as("Only source IDs ignore letter case")
			.isThrownBy(() -> enforcer.verifyMetadata(meta))
			;
		// @formatter:on
	}

	private static AntPathMatcher caseSensitivePathMatcher() {
		final AntPathMatcher matcher = new AntPathMatcher();
		matcher.setCaseSensitive(true);
		return matcher;
	}

}
