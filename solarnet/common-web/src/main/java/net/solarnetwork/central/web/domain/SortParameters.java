/* ==================================================================
 * SortParameters.java - 16/12/2026 6:10:24 pm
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

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Sort query parameters.
 *
 * <p>
 * Two sort descriptors are documented, as {@code sorts[0]} and
 * {@code sorts[1]}. API methods override the sort key getters to list the keys
 * they support.
 * </p>
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
public interface SortParameters {

	/**
	 * Get the first sort key.
	 *
	 * @return the sort key
	 */
	@JsonProperty("sorts[0].sortKey")
	@Schema(description = ApiDocs.SORT_KEY_DESCRIPTION + " " + ApiDocs.SORT_NOTE)
	String getSort0Key();

	/**
	 * Get the first sort descending flag.
	 *
	 * @return {@code true} to sort the first key in descending order
	 */
	@JsonProperty("sorts[0].descending")
	@Schema(description = "If `true`, sort `sorts[0].sortKey` in descending order. "
			+ "The default is ascending order.")
	Boolean getSort0Descending();

	/**
	 * Get the second sort key.
	 *
	 * @return the sort key
	 */
	@JsonProperty("sorts[1].sortKey")
	@Schema(description = "A second property name to sort the results by, after `sorts[0].sortKey`.")
	String getSort1Key();

	/**
	 * Get the second sort descending flag.
	 *
	 * @return {@code true} to sort the second key in descending order
	 */
	@JsonProperty("sorts[1].descending")
	@Schema(description = "If `true`, sort `sorts[1].sortKey` in descending order. "
			+ "The default is ascending order.")
	Boolean getSort1Descending();

}
