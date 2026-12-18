/* ==================================================================
 * UserMetadataResponse.java - 16/12/2026 6:10:31 pm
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
import net.solarnetwork.central.web.domain.MetadataResponse;

/**
 * The metadata of a user.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "UserMetadata", description = "The metadata of a user account.")
@JsonPropertyOrder({ "userId", "created", "updated", "m", "pm", "t" })
public interface UserMetadataResponse extends MetadataResponse {

	/**
	 * Get the user ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The user ID.", example = "123")
	Long getUserId();

	/**
	 * Get the creation date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the metadata was created, in `yyyy-MM-dd "
			+ "HH:mm:ss.SSS'Z'` form in the UTC time zone, "
			+ "without the fraction of a second when it is zero.", example = "2026-12-16 09:00:00.123Z")
	String getCreated();

	/**
	 * Get the update date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the metadata was last updated, in the " + "same form as `created`.",
			example = "2026-12-16 09:05:00.456Z")
	String getUpdated();

}
