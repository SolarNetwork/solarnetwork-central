/* ==================================================================
 * GeneratedSecurityTokenResponse.java - 18/12/2026 10:52:40 am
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
 * A newly generated security token, with its secret.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "GeneratedSecurityToken",
		description = "A newly generated security token, with its secret.")
@JsonPropertyOrder({ "id", "authSecret", "created", "userId", "name", "description", "status", "type",
		"expired", "policy" })
public interface GeneratedSecurityTokenResponse extends SecurityTokenResponse {

	/**
	 * Get the token secret.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The token secret. It is returned only here, when the token is generated: store it
			somewhere safe, as no SolarNetwork API returns it again.""",
			example = "dA8PH2yjmE3QpTVaxbw9VS6Z")
	String getAuthSecret();

}
