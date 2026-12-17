/* ==================================================================
 * PagedResultsResponse.java - 16/12/2026 6:10:28 pm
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

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * A paged results object.
 *
 * <p>
 * API methods that return paged results extend this with a {@code results}
 * property.
 * </p>
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.1
 */
@JsonPropertyOrder({ "totalResults", "startingOffset", "returnedResultCount" })
public interface PagedResultsResponse {

	/**
	 * Get the total result count.
	 *
	 * @return the total result count
	 */
	@Schema(description = "The total number of results available, if known.", example = "2")
	Long getTotalResults();

	/**
	 * Get the starting offset.
	 *
	 * @return the starting offset
	 */
	@Schema(description = "The offset of the first returned result within all results.", example = "0")
	Long getStartingOffset();

	/**
	 * Get the returned result count.
	 *
	 * @return the returned result count
	 */
	@Schema(description = "The number of results returned.", example = "2")
	Integer getReturnedResultCount();

}
