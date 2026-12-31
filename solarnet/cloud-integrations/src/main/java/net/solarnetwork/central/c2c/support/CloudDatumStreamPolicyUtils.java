/* ==================================================================
 * CloudDatumStreamPolicyUtils.java - 31/12/2026 5:00:00 pm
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

package net.solarnetwork.central.c2c.support;

import static net.solarnetwork.central.datum.support.DatumUtils.SOURCE_ID_MATCHER;
import java.util.Locale;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamSources;
import net.solarnetwork.central.support.AntPatternUtils;
import net.solarnetwork.domain.SecurityPolicy;

/**
 * Helper methods to apply security policies to cloud datum streams.
 *
 * @author matt
 * @version 1.0
 */
public final class CloudDatumStreamPolicyUtils {

	private CloudDatumStreamPolicyUtils() {
		// not available
	}

	/**
	 * Get the source IDs a policy is restricted to.
	 *
	 * @param policy
	 *        the policy
	 * @return the source IDs, or an empty set if not restricted; never
	 *         {@code null}
	 */
	public static Set<String> policySourceIds(final @Nullable SecurityPolicy policy) {
		final Set<String> sourceIds = (policy != null ? policy.getSourceIds() : null);
		return (sourceIds != null ? sourceIds : Set.of());
	}

	/**
	 * Get the node IDs a policy is restricted to.
	 *
	 * @param policy
	 *        the policy
	 * @return the node IDs, or an empty set if not restricted; never
	 *         {@code null}
	 */
	public static Set<Long> policyNodeIds(final @Nullable SecurityPolicy policy) {
		final Set<Long> nodeIds = (policy != null ? policy.getNodeIds() : null);
		return (nodeIds != null ? nodeIds : Set.of());
	}

	/**
	 * Test if a policy allows the node of a datum stream.
	 *
	 * @param policy
	 *        the policy
	 * @param datumStream
	 *        the datum stream
	 * @return {@code true} if the policy does not restrict nodes, or allows the
	 *         node of the datum stream, or the datum stream does not have a
	 *         node
	 */
	public static boolean policyAllowsNode(final @Nullable SecurityPolicy policy,
			final CloudDatumStreamConfiguration datumStream) {
		final Set<Long> policyNodeIds = policyNodeIds(policy);
		return policyNodeIds.isEmpty() || !datumStream.hasNodeId()
				|| policyNodeIds.contains(datumStream.nodeId());
	}

	/**
	 * Test if a policy allows every source a datum stream can produce.
	 *
	 * <p>
	 * A datum stream that does not produce any source is not allowed by a
	 * policy that restricts sources.
	 * </p>
	 *
	 * @param policy
	 *        the policy
	 * @param sources
	 *        the sources of the datum stream
	 * @return {@code true} if the policy does not restrict sources, or allows
	 *         all the given ones
	 */
	public static boolean policyAllowsSources(final @Nullable SecurityPolicy policy,
			final CloudDatumStreamSources sources) {
		final Set<String> policySourceIds = policySourceIds(policy);
		return policySourceIds.isEmpty() || (!sources.isEmpty()
				&& sources.sourceIds().stream().allMatch(s -> allowsSource(policySourceIds, s))
				&& sources.sourceIdPrefixes().stream()
						.allMatch(s -> allowsSourcesUnder(policySourceIds, s)));
	}

	/**
	 * Test if a policy might allow any of the sources a datum stream can
	 * produce.
	 *
	 * @param policy
	 *        the policy
	 * @param sources
	 *        the sources of the datum stream
	 * @return {@code true} if the policy does not restrict sources, or might
	 *         allow at least one of the given ones
	 */
	public static boolean policyMightAllowAnySource(final @Nullable SecurityPolicy policy,
			final CloudDatumStreamSources sources) {
		final Set<String> policySourceIds = policySourceIds(policy);
		return policySourceIds.isEmpty()
				|| sources.sourceIds().stream().anyMatch(s -> allowsSource(policySourceIds, s))
				|| sources.sourceIdPrefixes().stream().anyMatch(prefix -> policySourceIds.stream()
						.anyMatch(p -> SOURCE_ID_MATCHER.matchStart(p, prefix)));
	}

	/**
	 * Test if a source ID is allowed; a source ID that is a pattern never is.
	 *
	 * @param policySourceIds
	 *        the source IDs of the policy
	 * @param sourceId
	 *        the source ID to test
	 * @return {@code true} if one of the policy source IDs matches
	 */
	public static boolean allowsSource(final Set<String> policySourceIds,
			final @Nullable String sourceId) {
		return sourceId != null && !SOURCE_ID_MATCHER.isPattern(sourceId)
				&& policySourceIds.stream().anyMatch(p -> SOURCE_ID_MATCHER.match(p, sourceId));
	}

	/**
	 * Test if all source IDs that start with a prefix are allowed.
	 */
	private static boolean allowsSourcesUnder(final Set<String> policySourceIds, final String prefix) {
		return !SOURCE_ID_MATCHER.isPattern(prefix)
				&& policySourceIds.stream().anyMatch(p -> AntPatternUtils
						.covers(p.toLowerCase(Locale.ROOT), prefix.toLowerCase(Locale.ROOT) + "/**"));
	}

}
