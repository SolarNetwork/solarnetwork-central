/* ==================================================================
 * CombiningParameters.java - 16/12/2026 6:10:20 pm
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
 * Virtual ID combining query parameters.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
public interface CombiningParameters {

	/**
	 * Get the combining type.
	 *
	 * @return the combining type
	 */
	@Schema(description = "An optional [combining type](" + ApiDocs.QUERY_ENUMERATED_TYPES_URL
			+ "#combining-types) to combine aggregate results into virtual ones. A type here needs "
			+ "some combination of `nodeIdMaps` and `sourceIdMaps` parameters as well, and an "
			+ "`aggregation`. See " + ApiDocs.VIRTUAL_IDS_LINK + " for more information.",
			allowableValues = { "Sum", "Average", "Difference" })
	String getCombiningType();

	/**
	 * Get the node ID mappings.
	 *
	 * @return the mappings
	 */
	@Schema(description = """
			Return combined node IDs as virtual node IDs using the `combiningType`. Each value has
			the form `VID:IDLIST`, where `VID` is a virtual node ID (integer) and `IDLIST` is a
			comma-delimited list of real node IDs. Repeat the parameter to assign more than one
			virtual ID.""")
	String[] getNodeIdMaps();

	/**
	 * Get the source ID mappings.
	 *
	 * @return the mappings
	 */
	@Schema(description = """
			Return combined source IDs as virtual source IDs using the `combiningType`. Each value
			has the form `VID:IDLIST`, where `VID` is a virtual source ID and `IDLIST` is a
			comma-delimited list of real source IDs. Repeat the parameter to assign more than one
			virtual ID.""")
	String[] getSourceIdMaps();

}
