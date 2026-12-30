/* ==================================================================
 * SecurityPolicyUtils.java - 24/12/2026 2:47:10 pm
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

package net.solarnetwork.central.security;

import java.util.Set;
import org.jspecify.annotations.Nullable;
import org.springframework.util.AntPathMatcher;
import org.springframework.util.PathMatcher;
import org.springframework.util.StringUtils;
import net.solarnetwork.domain.SecurityPolicy;

/**
 * Utilities for security policies.
 *
 * <p>
 * This class does not use Spring Security, so apps without that can use it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
public final class SecurityPolicyUtils {

	private SecurityPolicyUtils() {
		// not available
	}

	/**
	 * Test if a policy is unrestricted.
	 *
	 * <p>
	 * The {@code notAfter} and {@code refreshAllowed} properties are not
	 * considered.
	 * </p>
	 *
	 * @param policy
	 *        the policy to test; {@code null} will be treated as unrestricted
	 * @return {@code true} if {@code policy} is {@code null} or has no
	 *         restrictions
	 */
	public static boolean policyIsUnrestricted(@Nullable SecurityPolicy policy) {
		if ( policy == null ) {
			return true;
		}
		return policy.getAggregations() == null && policy.getApiPaths() == null
				&& policy.getLocationPrecisions() == null && policy.getMinAggregation() == null
				&& policy.getMinLocationPrecision() == null && policy.getNodeIds() == null
				&& policy.getNodeMetadataPaths() == null && policy.getSourceIds() == null
				&& policy.getUserMetadataPaths() == null;
	}

	/**
	 * Test if a policy might allow access to metadata at a path.
	 *
	 * <p>
	 * A policy allows individual metadata values by their path. So this returns
	 * {@code true} if a value at the path is allowed, and also if any values
	 * within an object at the path are. The metadata must still be restricted
	 * to the values the policy allows.
	 * </p>
	 *
	 * @param patterns
	 *        the metadata path patterns of the policy, or {@code null} or empty
	 *        if all metadata is allowed
	 * @param path
	 *        the metadata path to test, such as {@code /pm/foo}; the leading
	 *        slash is optional
	 * @return {@code true} if any metadata at {@code path} might be allowed
	 */
	public static boolean metadataPathMayBeAllowed(@Nullable Set<String> patterns, String path) {
		if ( patterns == null || patterns.isEmpty() ) {
			return true;
		}
		final String p = "/" + StringUtils.trimLeadingCharacter(path, '/');
		if ( p.endsWith("/") || p.contains("//") ) {
			// the path matcher ignores empty path segments, but the database does not
			return false;
		}
		final PathMatcher matcher = new AntPathMatcher();
		for ( String pattern : patterns ) {
			if ( matcher.match(pattern, p) || matcher.matchStart(pattern, p) ) {
				return true;
			}
		}
		return false;
	}

}
