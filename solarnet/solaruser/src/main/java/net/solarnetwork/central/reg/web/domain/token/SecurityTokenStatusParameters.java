/* ==================================================================
 * SecurityTokenStatusParameters.java - 18/12/2026 10:59:20 am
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

/**
 * A security token status to set.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "SecurityTokenStatusParameters", description = "A security token status to set.")
@JsonPropertyOrder({ "tokenId", "status" })
public interface SecurityTokenStatusParameters {

	/**
	 * Get the token ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the token to update.", requiredMode = Schema.RequiredMode.REQUIRED,
			example = "5Bt7IkWw42jw_peVVrbR")
	String getTokenId();

	/**
	 * Get the status.
	 *
	 * @return the value
	 */
	@Schema(description = "The status to set.", requiredMode = Schema.RequiredMode.REQUIRED,
			allowableValues = { "Active", "Disabled" })
	String getStatus();

}
