/* ==================================================================
 * SecurityTokenResponse.java - 18/12/2026 10:51:14 am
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

package net.solarnetwork.central.reg.web.domain.token;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;

/**
 * A security token.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "SecurityToken", description = "A security token.")
@JsonPropertyOrder({ "id", "created", "userId", "name", "description", "status", "type", "expired",
		"policy" })
public interface SecurityTokenResponse {

	/**
	 * Get the token ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The security token ID: 20 characters from `A`-`Z`, `a`-`z`, `0`-`9`, "
			+ "`-`, `.` and `_`.", example = "5Bt7IkWw42jw_peVVrbR")
	String getId();

	/**
	 * Get the creation date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the token was created, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-17 19:22:04.790981Z")
	String getCreated();

	/**
	 * Get the user ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the account that owns the token.", example = "123")
	Long getUserId();

	/**
	 * Get the name.
	 *
	 * @return the value
	 */
	@Schema(description = "A friendly name.", example = "Dashboard")
	String getName();

	/**
	 * Get the description.
	 *
	 * @return the value
	 */
	@Schema(description = "A description.", example = "Read-only access for the office dashboard.")
	String getDescription();

	/**
	 * Get the status.
	 *
	 * @return the value
	 */
	@Schema(description = "The token status. Only an `Active` token can be used.",
			allowableValues = { "Active", "Disabled" })
	String getStatus();

	/**
	 * Get the type.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The token type. A `User` token has full access to the account, including this API. A
			`ReadNodeData` token can only read the data of the account's nodes, with the SolarQuery
			API.""", allowableValues = { "User", "ReadNodeData" })
	String getType();

	/**
	 * Get the expired flag.
	 *
	 * @return the value
	 */
	@Schema(description = "`true` if the token's policy has a `notAfter` date that has passed.")
	Boolean getExpired();

	/**
	 * Get the policy.
	 *
	 * @return the value
	 */
	@Schema(description = "The token's security policy, if it has one.")
	SecurityPolicyResponse getPolicy();

}
