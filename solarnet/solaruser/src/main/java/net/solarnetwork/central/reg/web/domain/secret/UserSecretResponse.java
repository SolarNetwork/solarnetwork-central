/* ==================================================================
 * UserSecretResponse.java - 18/12/2026 10:05:02 am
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

package net.solarnetwork.central.reg.web.domain.secret;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;

/**
 * A user secret.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "UserSecret", description = "A secret. Its value is never returned.")
@JsonPropertyOrder({ "userId", "topic", "key", "created", "modified" })
public interface UserSecretResponse {

	/**
	 * Get the user ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the account that owns the secret.", example = "123")
	Long getUserId();

	/**
	 * Get the topic.
	 *
	 * @return the value
	 */
	@Schema(description = "The `key` of the key pair the secret is encrypted with.", example = "c2c/i9n")
	String getTopic();

	/**
	 * Get the key.
	 *
	 * @return the value
	 */
	@Schema(description = "The name of the secret, unique within its topic.",
			example = "my-service-password")
	String getKey();

	/**
	 * Get the creation date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the secret was first saved, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-17 20:33:01.367469Z")
	String getCreated();

	/**
	 * Get the modification date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the secret was last saved, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-17 20:33:01.75482Z")
	String getModified();

}
