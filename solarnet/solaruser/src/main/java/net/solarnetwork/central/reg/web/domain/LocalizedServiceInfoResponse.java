/* ==================================================================
 * LocalizedServiceInfoResponse.java - 27/12/2026 8:20:00 am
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

package net.solarnetwork.central.reg.web.domain;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * A choice to use in a configuration, with a name to show for it.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "LocalizedServiceInfo",
		description = "A choice to use in a configuration, with a name to show for it.")
@JsonPropertyOrder({ "id", "locale", "localizedName", "localizedDescription" })
public interface LocalizedServiceInfoResponse {

	/**
	 * Get the ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The value to use in a configuration.", example = "h")
	String getId();

	/**
	 * Get the locale.
	 *
	 * @return the value
	 */
	@Schema(description = "The language the names are for, as a language tag.", example = "en-NZ")
	String getLocale();

	/**
	 * Get the name.
	 *
	 * @return the value
	 */
	@Schema(description = "The name to show.", example = "Hour")
	String getLocalizedName();

	/**
	 * Get the description.
	 *
	 * @return the value
	 */
	@Schema(description = "A description to show.", example = "Hour")
	String getLocalizedDescription();

}
