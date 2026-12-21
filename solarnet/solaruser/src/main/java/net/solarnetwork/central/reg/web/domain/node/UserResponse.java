/* ==================================================================
 * UserResponse.java - 18/12/2026 4:24:28 pm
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
 * An account, as part of other objects.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "User", description = "An account.")
@JsonPropertyOrder({ "id", "created", "name", "email", "enabled", "locationId", "lang" })
public interface UserResponse {

	@Schema(description = "The account ID.", example = "123")
	Long getId();

	@Schema(description = "The date the account was created, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-15 21:32:37.453208Z")
	String getCreated();

	@Schema(description = "The account name.", example = "Tester Dude")
	String getName();

	@Schema(description = "The account email address.", example = "tester@localhost")
	String getEmail();

	@Schema(description = "`true` if the account is enabled.")
	Boolean getEnabled();

	@Schema(description = "The ID of the account's location.", example = "11536819")
	Long getLocationId();

	@Schema(description = "The account's language code, if set.", example = "en")
	String getLang();

}
