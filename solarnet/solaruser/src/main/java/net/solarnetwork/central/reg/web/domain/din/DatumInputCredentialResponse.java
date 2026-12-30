/* ==================================================================
 * DatumInputCredentialResponse.java - 30/12/2026 1:30:00 pm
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

package net.solarnetwork.central.reg.web.domain.din;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;

/**
 * A datum input credential.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "DatumInputCredential",
		description = "A username and password to post data to endpoints with. The password is never given.")
@JsonPropertyOrder({ "userId", "credentialId", "created", "modified", "enabled", "username", "expires",
		"expired", "tokenId" })
public interface DatumInputCredentialResponse {

	/**
	 * Get the user ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the account that owns the credential.", example = "123")
	Long getUserId();

	/**
	 * Get the credential ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the credential.", example = "1")
	Long getCredentialId();

	/**
	 * Get the creation date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the credential was created, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-30 01:30:00.123456Z")
	String getCreated();

	/**
	 * Get the modification date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the credential was last saved, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-30 01:30:00.123456Z")
	String getModified();

	/**
	 * Get the enabled flag.
	 *
	 * @return the value
	 */
	@Schema(description = "`true` if the credential is enabled. A disabled credential is refused.")
	Boolean getEnabled();

	/**
	 * Get the username.
	 *
	 * @return the value
	 */
	@Schema(description = "The username.", example = "my-meter")
	String getUsername();

	/**
	 * Get the expiration date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date from which the credential is refused, " + UserApiDocs.TIMESTAMP_FORM
			+ ", if it has one.", example = "2027-12-31 00:00:00Z")
	String getExpires();

	/**
	 * Get the expired flag.
	 *
	 * @return the value
	 */
	@Schema(description = "`true` if the `expires` date has passed.", example = "false")
	Boolean getExpired();

	/**
	 * Get the token ID.
	 *
	 * @return the value
	 */
	@Schema(description = DatumInputApiDocs.TOKEN_ID, example = DatumInputApiDocs.TOKEN_ID_EXAMPLE)
	String getTokenId();

}
