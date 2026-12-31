/* ==================================================================
 * OcppAuthorizationResponse.java - 31/12/2026 5:10:00 pm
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

package net.solarnetwork.central.reg.web.domain.ocpp;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;

/**
 * An identifier that can be presented to a charger, such as that of an RFID
 * card.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "OcppAuthorization", description = """
		An identifier that can be presented to a charger, such as that of an RFID card.""")
@JsonPropertyOrder({ "id", "created", "userId", "token", "enabled", "expired", "expiryDate",
		"parentId" })
public interface OcppAuthorizationResponse {

	/**
	 * Get the ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the authorization.", example = "4")
	Long getId();

	/**
	 * Get the created.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the authorization was created, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-31 02:30:00.123456Z")
	String getCreated();

	/**
	 * Get the user ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the account that owns the authorization.", example = "123")
	Long getUserId();

	/**
	 * Get the token.
	 *
	 * @return the value
	 */
	@Schema(description = "The identifier that is presented to a charger.", example = "E10F2832")
	String getToken();

	/**
	 * Get the enabled flag.
	 *
	 * @return the value
	 */
	@Schema(description = "`true` if the authorization can be used for charge sessions.")
	Boolean getEnabled();

	/**
	 * Get the expired flag.
	 *
	 * @return the value
	 */
	@Schema(description = "`true` if the `expiryDate` has passed.", example = "false")
	Boolean getExpired();

	/**
	 * Get the expiry date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date from which the authorization can not be used, "
			+ UserApiDocs.TIMESTAMP_FORM + ", if it has one.", example = "2030-01-01 00:00:00Z")
	String getExpiryDate();

	/**
	 * Get the parent ID.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The identifier of a group that the authorization belongs to, if any.""", example = "FLEET-1")
	String getParentId();

}
