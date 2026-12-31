/* ==================================================================
 * OcppCredentialResponse.java - 31/12/2026 5:17:00 pm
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

import java.util.List;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;

/**
 * A username and password that chargers connect with.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "OcppCredential", description = "A username and password that chargers connect with.")
@JsonPropertyOrder({ "id", "created", "userId", "username", "allowedChargePoints", "password" })
public interface OcppCredentialResponse {

	/**
	 * Get the ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the credentials.", example = "8")
	Long getId();

	/**
	 * Get the created.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the credentials were created, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-31 02:30:00.123456Z")
	String getCreated();

	/**
	 * Get the user ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the account that owns the credentials.", example = "123")
	Long getUserId();

	/**
	 * Get the username.
	 *
	 * @return the value
	 */
	@Schema(description = "The username.", example = "supercharger123")
	String getUsername();

	/**
	 * Get the allowed charge points.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The `info.id` identifiers of the chargers that can connect with the credentials. If left
			out, or empty, any charger of the account can.""", example = "[\"CP0001\"]")
	List<String> getAllowedChargePoints();

	/**
	 * Get the password.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The generated password. It is only in the response of the request that creates credentials
			without a password.""", example = "mIhzTvVyn2mRtNIL7vVjUg")
	String getPassword();

}
