/* ==================================================================
 * AuthenticationResponse.java - 16/12/2026 6:10:33 pm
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

package net.solarnetwork.central.query.web.domain;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * The authenticated actor of a request.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "Authentication", description = "The authenticated actor of a request.")
@JsonPropertyOrder({ "userId", "token", "tokenType" })
public interface AuthenticationResponse {

	/**
	 * Get the user ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The SolarNetwork account ID that owns the token.", example = "123")
	Long getUserId();

	/**
	 * Get the token.
	 *
	 * @return the value
	 */
	@Schema(description = "The security token authorized on the request.",
			example = "abcdefghijklmnopqrst")
	String getToken();

	/**
	 * Get the token type.
	 *
	 * @return the value
	 */
	@Schema(description = "The type of the token.", allowableValues = { "ReadNodeData", "User" })
	String getTokenType();

}
