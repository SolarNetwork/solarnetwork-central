/* ==================================================================
 * Dnp3ServerAuthorizationResponse.java - 1/01/2027 5:30:00 pm
 *
 * Copyright 2027 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.reg.web.domain.dnp3;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;

/**
 * A DNP3 server authorization.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "Dnp3ServerAuthorization",
		description = "A client certificate that can connect to a server.")
@JsonPropertyOrder({ "userId", "serverId", "identifier", "created", "modified", "enabled", "name" })
public interface Dnp3ServerAuthorizationResponse {

	/**
	 * Get the user ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the account that owns the authorization.", example = "123")
	Long getUserId();

	/**
	 * Get the server ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the server.", example = "1")
	Long getServerId();

	/**
	 * Get the identifier.
	 *
	 * @return the value
	 */
	@Schema(description = "The subject distinguished name of the client certificate.",
			example = "CN=example.com,C=NZ")
	String getIdentifier();

	/**
	 * Get the creation date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the authorization was created, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2027-01-01 01:30:00.123456Z")
	String getCreated();

	/**
	 * Get the modification date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the authorization was last saved, " + UserApiDocs.TIMESTAMP_FORM
			+ ".", example = "2027-01-01 01:30:00.123456Z")
	String getModified();

	/**
	 * Get the enabled flag.
	 *
	 * @return the value
	 */
	@Schema(description = "`true` if the client can connect, as long as the server is enabled, too.")
	Boolean getEnabled();

	/**
	 * Get the name.
	 *
	 * @return the value
	 */
	@Schema(description = "The name, for display.", example = "Test Server Auth")
	String getName();

}
