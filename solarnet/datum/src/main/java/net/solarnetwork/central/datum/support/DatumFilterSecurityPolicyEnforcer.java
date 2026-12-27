/* ==================================================================
 * DatumFilterSecurityPolicyEnforcer.java - 28/12/2026 9:00:00 am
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

package net.solarnetwork.central.datum.support;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import org.jspecify.annotations.Nullable;
import org.springframework.util.AntPathMatcher;
import org.springframework.util.PathMatcher;
import net.solarnetwork.central.datum.domain.DatumFilterCommand;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.SecurityPolicyEnforcer;
import net.solarnetwork.domain.SecurityPolicy;

/**
 * Enforce the node and source IDs of a {@link SecurityPolicy} on a datum filter
 * that is saved, to be used later.
 *
 * <p>
 * The rules are:
 * </p>
 *
 * <ul>
 * <li>A filter without node or source IDs applies to all of them, so is
 * restricted to those of the security policy.</li>
 * <li>Node and source IDs the security policy does not allow are removed. If
 * none remain then access is denied.</li>
 * <li>A source ID pattern is only allowed if a security policy pattern matches
 * everything it can match. Any other pattern is replaced by the security policy
 * source IDs it matches, not including security policy patterns.</li>
 * <li>An empty list of node or source IDs matches nothing, and is not
 * changed.</li>
 * </ul>
 *
 * @author matt
 * @version 1.0
 */
public final class DatumFilterSecurityPolicyEnforcer {

	private static final PathMatcher SOURCE_ID_MATCHER;
	static {
		final AntPathMatcher antMatch = new AntPathMatcher();
		antMatch.setCachePatterns(false);
		antMatch.setCaseSensitive(true);
		SOURCE_ID_MATCHER = antMatch;
	}

	private final @Nullable SecurityPolicy policy;
	private final @Nullable Object principal;

	/**
	 * Constructor.
	 *
	 * @param policy
	 *        the security policy to enforce, or {@code null} for no restriction
	 * @param principal
	 *        the principal the security policy belongs to
	 */
	public DatumFilterSecurityPolicyEnforcer(@Nullable SecurityPolicy policy,
			@Nullable Object principal) {
		super();
		this.policy = policy;
		this.principal = principal;
	}

	/**
	 * Test if the security policy restricts node or source IDs.
	 *
	 * @return {@code true} if node or source IDs are restricted
	 */
	public boolean restrictsDatum() {
		return policy != null && !(isEmpty(policy.getNodeIds()) && isEmpty(policy.getSourceIds()));
	}

	/**
	 * Restrict a filter to the datum the security policy allows.
	 *
	 * @param filter
	 *        the filter to restrict, or {@code null} for one that matches
	 *        everything
	 * @return {@code filter} if the security policy allows all the datum it
	 *         matches, or else a restricted copy
	 * @throws AuthorizationException
	 *         if the security policy allows none of the nodes, or none of the
	 *         sources, of the filter
	 */
	@SuppressWarnings("ReferenceEquality")
	public @Nullable DatumFilterCommand restrict(@Nullable DatumFilterCommand filter) {
		if ( !restrictsDatum() ) {
			return filter;
		}
		final Long[] nodeIds = (filter != null ? filter.getNodeIds() : null);
		final String[] sourceIds = (filter != null ? filter.getSourceIds() : null);

		final var enforcer = new SecurityPolicyEnforcer(policy, principal, null, SOURCE_ID_MATCHER);
		final Long[] allowedNodeIds = restrict(nodeIds, enforcer::verifyNodeIds);
		final String[] allowedSourceIds = restrict(sourceIds, enforcer::verifySourceIds);
		if ( allowedNodeIds == nodeIds && allowedSourceIds == sourceIds ) {
			return filter;
		}

		final DatumFilterCommand restricted = (filter != null ? new DatumFilterCommand(filter)
				: new DatumFilterCommand());
		restricted.setNodeIds(allowedNodeIds);
		restricted.setSourceIds(allowedSourceIds);
		return restricted;
	}

	/**
	 * Restrict filter values.
	 *
	 * @param values
	 *        the values, where {@code null} matches everything and an empty
	 *        array nothing
	 * @param verifier
	 *        verifies the values, where both {@code null} and an empty array
	 *        match everything
	 * @return {@code values} if they are all allowed, or else the allowed ones
	 */
	private static <T> T @Nullable [] restrict(T @Nullable [] values,
			Function<T @Nullable [], T @Nullable []> verifier) {
		if ( values == null ) {
			return verifier.apply(null);
		}
		// null values never match anything
		final T[] given = Arrays.stream(values).filter(Objects::nonNull).distinct()
				.toArray(len -> Arrays.copyOf(values, len));
		if ( given.length < 1 ) {
			return values;
		}
		final T[] allowed = verifier.apply(given);
		return (allowed == null
				|| new HashSet<>(Arrays.asList(allowed)).equals(new HashSet<>(Arrays.asList(given)))
						? values
						: allowed);
	}

	/**
	 * Test if the security policy allows all the datum a filter matches.
	 *
	 * @param filter
	 *        the filter to test, or {@code null} for one that matches
	 *        everything
	 * @return {@code true} if {@code filter} is allowed as it is
	 */
	@SuppressWarnings("ReferenceEquality")
	public boolean allows(@Nullable DatumFilterCommand filter) {
		try {
			return restrict(filter) == filter;
		} catch ( AuthorizationException e ) {
			return false;
		}
	}

	private static boolean isEmpty(@Nullable Set<?> set) {
		return (set == null || set.isEmpty());
	}

}
