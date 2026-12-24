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

import org.jspecify.annotations.Nullable;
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

}
