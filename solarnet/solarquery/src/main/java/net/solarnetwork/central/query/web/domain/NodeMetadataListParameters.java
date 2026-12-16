/* ==================================================================
 * NodeMetadataListParameters.java - 16/12/2026 6:10:17 pm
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
import net.solarnetwork.central.web.domain.ApiDocs;
import net.solarnetwork.central.web.domain.NodeIdsParameters;
import net.solarnetwork.central.web.domain.PagingParameters;
import net.solarnetwork.central.web.domain.SortParameters;

/**
 * The query parameters of the node metadata list method.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@JsonPropertyOrder({ "nodeId", "nodeIds", "metadataFilter", "max", "offset", "sorts[0].sortKey",
		"sorts[0].descending", "sorts[1].sortKey", "sorts[1].descending" })
public interface NodeMetadataListParameters extends NodeIdsParameters, PagingParameters, SortParameters {

	/**
	 * Get the node ID.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = "The ID of a single node to get metadata for.")
	Long getNodeId();

	/**
	 * Get the node IDs.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = "A list of node IDs to get metadata for. If not "
			+ "provided, the metadata of all the nodes the "
			+ "request is authorized to access is returned. " + ApiDocs.LIST_FORMS)
	Long[] getNodeIds();

	/**
	 * Get the metadata filter.
	 *
	 * @return the value
	 */
	@Schema(description = "An optional " + ApiDocs.METADATA_FILTER_LINK + " to limit the results to.")
	String getMetadataFilter();

	/**
	 * Get the first sort key.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = ApiDocs.SORT_KEY_DESCRIPTION + " " + ApiDocs.SORT_NOTE,
			allowableValues = { "created", "node", "updated" })
	String getSort0Key();

	/**
	 * Get the second sort key.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = "A second property name to sort the results by, "
			+ "after `sorts[0].sortKey`.", allowableValues = { "created", "node", "updated" })
	String getSort1Key();

}
