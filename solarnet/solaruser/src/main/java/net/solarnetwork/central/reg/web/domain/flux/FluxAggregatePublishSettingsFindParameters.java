/* ==================================================================
 * FluxAggregatePublishSettingsFindParameters.java - 18/12/2026 10:26:40 am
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

package net.solarnetwork.central.reg.web.domain.flux;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.web.domain.ApiDocs;
import net.solarnetwork.central.web.domain.PagingParameters;

/**
 * SolarFlux aggregate datum publish settings search criteria.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "FluxAggregatePublishSettingsFindParameters",
		description = "SolarFlux aggregate datum publish settings search criteria.")
@JsonPropertyOrder({ "nodeId", "nodeIds", "sourceId", "sourceIds", "max", "offset" })
public interface FluxAggregatePublishSettingsFindParameters extends PagingParameters {

	/**
	 * Get the node ID.
	 *
	 * @return the value
	 */
	@Schema(description = "A single node ID that the settings' node IDs must include. Settings "
			+ "that apply to all nodes do not match.")
	Long getNodeId();

	/**
	 * Get the node IDs.
	 *
	 * @return the value
	 */
	@Schema(description = "A list of node IDs, any of which the settings' node IDs must include. "
			+ "Settings that apply to all nodes do not match. " + ApiDocs.LIST_FORMS)
	Long[] getNodeIds();

	/**
	 * Get the source ID.
	 *
	 * @return the value
	 */
	@Schema(description = "A single source ID that the settings' source IDs must include. Settings "
			+ "that apply to all sources do not match.")
	String getSourceId();

	/**
	 * Get the source IDs.
	 *
	 * @return the value
	 */
	@Schema(description = "A list of source IDs, any of which the settings' source IDs must "
			+ "include. Settings that apply to all sources do not match. " + ApiDocs.LIST_FORMS)
	String[] getSourceIds();

}
