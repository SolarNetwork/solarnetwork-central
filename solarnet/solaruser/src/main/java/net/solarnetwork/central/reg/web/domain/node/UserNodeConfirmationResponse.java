/* ==================================================================
 * UserNodeConfirmationResponse.java - 18/12/2026 4:29:03 pm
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

package net.solarnetwork.central.reg.web.domain.node;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;

/**
 * A node invitation that is waiting for its node.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "UserNodeConfirmation", description = """
		An invitation for a node to join the account, waiting for the node to accept it.""")
@JsonPropertyOrder({ "id", "userId", "created", "confirmationKey", "securityPhrase", "country",
		"timeZoneId", "user" })
public interface UserNodeConfirmationResponse {

	@Schema(description = "The invitation ID.", example = "2")
	Long getId();

	@Schema(description = "The ID of the account that made the invitation.", example = "123")
	Long getUserId();

	@Schema(description = "The date of the invitation, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-18 02:45:54.286719Z")
	String getCreated();

	@Schema(description = """
			The invitation's confirmation key, which the node gives to the
			[associate](#tag/node/POST/associate.{format}) method.""",
			example = "3d0c1f4c9b5e6a7d8f9e0a1b2c3d4e5f")
	String getConfirmationKey();

	@Schema(description = """
			The phrase the node shows when it reads the invitation, so the person setting it up
			can check that the invitation is from this account.""", example = "Mellow yellow")
	String getSecurityPhrase();

	@Schema(description = "The 2-character country code for the new node's location.", example = "NZ")
	String getCountry();

	@Schema(description = "The time zone identifier for the new node's location.",
			example = "Pacific/Auckland")
	String getTimeZoneId();

	@Schema(description = "The account that made the invitation.")
	UserResponse getUser();

}
