/* ==================================================================
 * LocationIdsParameters.java - 16/12/2026 6:10:13 pm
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

package net.solarnetwork.central.web.domain;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Location ID query parameters.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
public interface LocationIdsParameters {

	/**
	 * Get the location ID.
	 *
	 * @return the location ID
	 */
	@Schema(description = "The ID of a single location.")
	Long getLocationId();

	/**
	 * Get the location IDs.
	 *
	 * @return the location IDs
	 */
	@Schema(description = "A list of location IDs. " + ApiDocs.LIST_FORMS)
	Long[] getLocationIds();

}
