/* ==================================================================
 * DatumExpirePolicyResponse.java - 27/12/2026 8:20:00 am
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

package net.solarnetwork.central.reg.web.domain.expire;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;

/**
 * A datum expire policy.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "DatumExpirePolicy",
		description = "A policy that deletes the datum of an account when they reach an age.")
@JsonPropertyOrder({ "id", "created", "userId", "name", "serviceIdentifier", "active", "expireDays",
		"datumFilter", "tokenId" })
public interface DatumExpirePolicyResponse {

	/**
	 * Get the policy ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The policy ID.", example = ExpireApiDocs.POLICY_ID_EXAMPLE)
	Long getId();

	/**
	 * Get the creation date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the policy was created, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-24 02:30:00.692667Z")
	String getCreated();

	/**
	 * Get the user ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the account that owns the policy.", example = "42")
	Long getUserId();

	/**
	 * Get the name.
	 *
	 * @return the value
	 */
	@Schema(description = "The name of the policy.", example = "Raw power after 2y")
	String getName();

	/**
	 * Get the service identifier.
	 *
	 * @return the value
	 */
	@Schema(description = ExpireApiDocs.SERVICE_IDENTIFIER, example = ExpireApiDocs.SERVICE_ID)
	String getServiceIdentifier();

	/**
	 * Get the active flag.
	 *
	 * @return the value
	 */
	@Schema(description = ExpireApiDocs.ACTIVE, example = "false")
	boolean getActive();

	/**
	 * Get the age of the datum to delete, in days.
	 *
	 * @return the value
	 */
	@Schema(description = ExpireApiDocs.EXPIRE_DAYS, example = "730")
	int getExpireDays();

	/**
	 * Get the datum filter.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The datum the policy applies to. Left out if the policy was saved without a filter, and then
			the policy applies to all the datum of the account, but not to their aggregates.""")
	DatumExpireFilterResponse getDatumFilter();

	/**
	 * Get the token ID.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The ID of the security token the policy was last saved with. Left out if it was saved in the
			SolarUser web application, and then no token limits the policy.""",
			example = ExpireApiDocs.TOKEN_ID_EXAMPLE)
	String getTokenId();

}
