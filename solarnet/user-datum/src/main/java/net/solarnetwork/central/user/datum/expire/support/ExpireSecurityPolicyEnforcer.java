/* ==================================================================
 * ExpireSecurityPolicyEnforcer.java - 27/12/2026 2:10:00 pm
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

package net.solarnetwork.central.user.datum.expire.support;

import static net.solarnetwork.central.domain.EntityConstants.isAssigned;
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
import net.solarnetwork.central.security.AuthorizationException.Reason;
import net.solarnetwork.central.security.SecurityPolicyEnforcer;
import net.solarnetwork.central.user.datum.expire.domain.ExpireUserDataConfiguration;
import net.solarnetwork.domain.SecurityPolicy;

/**
 * Enforce the node and source IDs of a {@link SecurityPolicy} on datum expire
 * policies.
 *
 * <p>
 * This is used both to verify an expire policy when it is accessed, and to
 * restrict the datum it applies to when it is executed, so both follow the same
 * rules:
 * </p>
 *
 * <ul>
 * <li>An expire policy without node or source IDs applies to all of them, so is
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
public final class ExpireSecurityPolicyEnforcer {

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
	public ExpireSecurityPolicyEnforcer(@Nullable SecurityPolicy policy, @Nullable Object principal) {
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
	 * Restrict an expire policy to the datum the security policy allows.
	 *
	 * @param config
	 *        the expire policy to restrict
	 * @return {@code config} if the security policy allows all the datum it
	 *         applies to, or else a restricted copy
	 * @throws AuthorizationException
	 *         if the security policy allows none of the nodes, or none of the
	 *         sources, of the expire policy
	 */
	@SuppressWarnings("ReferenceEquality")
	public ExpireUserDataConfiguration restrict(ExpireUserDataConfiguration config) {
		if ( !restrictsDatum() ) {
			return config;
		}
		final DatumFilterCommand filter = config.getFilter();
		if ( filter == null && config.getFilterJson() != null ) {
			// do not treat a filter that cannot be parsed as one that matches everything
			throw accessDenied(config);
		}
		final Long[] nodeIds = (filter != null ? filter.getNodeIds() : null);
		final String[] sourceIds = (filter != null ? filter.getSourceIds() : null);

		final var enforcer = new SecurityPolicyEnforcer(policy, principal, null, SOURCE_ID_MATCHER);
		final Long[] allowedNodeIds = restrict(nodeIds, enforcer::verifyNodeIds);
		final String[] allowedSourceIds = restrict(sourceIds, enforcer::verifySourceIds);
		if ( allowedNodeIds == nodeIds && allowedSourceIds == sourceIds ) {
			return config;
		}

		final DatumFilterCommand restricted = (filter != null ? new DatumFilterCommand(filter)
				: new DatumFilterCommand());
		restricted.setNodeIds(allowedNodeIds);
		restricted.setSourceIds(allowedSourceIds);
		return config.copyWithFilter(restricted);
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
	 * Test if the security policy allows all the datum an expire policy applies
	 * to.
	 *
	 * @param config
	 *        the expire policy to test
	 * @return {@code true} if {@code config} is allowed as it is
	 */
	@SuppressWarnings("ReferenceEquality")
	public boolean allows(ExpireUserDataConfiguration config) {
		try {
			return restrict(config) == config;
		} catch ( AuthorizationException e ) {
			return false;
		}
	}

	/**
	 * Require the security policy to allow all the datum an expire policy
	 * applies to.
	 *
	 * @param config
	 *        the expire policy to verify
	 * @throws AuthorizationException
	 *         if {@code config} is not allowed as it is
	 */
	public void requireAllowed(ExpireUserDataConfiguration config) {
		if ( !allows(config) ) {
			throw accessDenied(config);
		}
	}

	private static AuthorizationException accessDenied(ExpireUserDataConfiguration config) {
		final Long id = config.getId();
		return new AuthorizationException(Reason.ACCESS_DENIED,
				id != null && isAssigned(id) ? id : config.getName());
	}

	private static boolean isEmpty(@Nullable Set<?> set) {
		return (set == null || set.isEmpty());
	}

}
