/* ==================================================================
 * SecurityTokenInfoParameters.java - 18/12/2026 10:58:12 am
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
 * Security token information to update.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "SecurityTokenInfoParameters", description = "Security token information to update.")
@JsonPropertyOrder({ "tokenId", "name", "description" })
public interface SecurityTokenInfoParameters {

	/**
	 * Get the token ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the token to update.", requiredMode = Schema.RequiredMode.REQUIRED,
			example = "5Bt7IkWw42jw_peVVrbR")
	String getTokenId();

	/**
	 * Get the name.
	 *
	 * @return the value
	 */
	@Schema(description = "The name to set. If not given, or blank, the token's name is removed.",
			example = "Dashboard")
	String getName();

	/**
	 * Get the description.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The description to set. If not given, or blank, the token's description is
			removed.""", example = "Read-only access for the office dashboard.")
	String getDescription();

}
