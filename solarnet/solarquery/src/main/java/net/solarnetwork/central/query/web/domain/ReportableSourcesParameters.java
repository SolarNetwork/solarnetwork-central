/* ==================================================================
 * ReportableSourcesParameters.java - 16/12/2026 6:10:15 pm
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
import net.solarnetwork.central.web.domain.DateRangeParameters;
import net.solarnetwork.central.web.domain.NodeIdsParameters;
import net.solarnetwork.central.web.domain.StreamAliasParameters;

/**
 * The query parameters of the reportable sources method.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.1
 */
@JsonPropertyOrder({ "nodeId", "nodeIds", "sourceId", "withNodeIds", "startDate", "endDate",
		"metadataFilter", "includeStreamAliases" })
public interface ReportableSourcesParameters
		extends NodeIdsParameters, DateRangeParameters, StreamAliasParameters {

	/**
	 * Get the node ID.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = "The node ID to get the sources for.")
	Long getNodeId();

	/**
	 * Get the node IDs.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = "A list of node IDs to get the sources for. " + ApiDocs.LIST_FORMS)
	Long[] getNodeIds();

	/**
	 * Get the source ID.
	 *
	 * @return the value
	 */
	@Schema(description = "An optional source ID " + ApiDocs.WILDCARD_PATTERN_LINK
			+ " to limit the results to only the source IDs that match it.")
	String getSourceId();

	/**
	 * Get the with node IDs flag.
	 *
	 * @return the value
	 */
	@Schema(description = "If `true` then always return node ID and source ID"
			+ " objects. Otherwise only source ID values are "
			+ "returned when a single node ID is given.")
	Boolean getWithNodeIds();

	/**
	 * Get the start date.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = "An optional start date, " + ApiDocs.DATE_FORMS
			+ ", to restrict the query range to. If omitted, the "
			+ "first available data of the node is used. The date"
			+ " must be provided in the UTC time zone.")
	String getStartDate();

	/**
	 * Get the end date.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = "An optional end date, " + ApiDocs.DATE_FORMS
			+ ", to restrict the query range to. If omitted, the "
			+ "most recently available data of the node is used. "
			+ "The date must be provided in the UTC time zone.")
	String getEndDate();

	/**
	 * Get the metadata filter.
	 *
	 * @return the value
	 */
	@Schema(description = "An optional " + ApiDocs.METADATA_FILTER_LINK
			+ " to limit the results to. If provided, the `startDate` and `endDate` dates are ignored. "
			+ ApiDocs.METADATA_FILTER_NOTE)
	String getMetadataFilter();

}
