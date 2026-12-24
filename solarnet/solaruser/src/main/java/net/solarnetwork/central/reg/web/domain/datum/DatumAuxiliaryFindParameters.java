/* ==================================================================
 * DatumAuxiliaryFindParameters.java - 25/12/2026 7:03:23 am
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

package net.solarnetwork.central.reg.web.domain.datum;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.web.domain.ApiDocs;
import net.solarnetwork.central.web.domain.DateRangeParameters;
import net.solarnetwork.central.web.domain.LocalDateRangeParameters;
import net.solarnetwork.central.web.domain.NodeIdsParameters;
import net.solarnetwork.central.web.domain.PagingParameters;
import net.solarnetwork.central.web.domain.SortParameters;
import net.solarnetwork.central.web.domain.SourceIdsParameters;

/**
 * Datum auxiliary record search criteria, or the ID of one record.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "DatumAuxiliaryFindParameters", description = "Datum auxiliary record search criteria.")
@JsonPropertyOrder({ "nodeId", "nodeIds", "sourceId", "sourceIds", "startDate", "endDate",
		"localStartDate", "localEndDate", "datumAuxiliaryType", "metadataFilter",
		"withoutTotalResultsCount", "max", "offset", "sorts[0].sortKey", "sorts[0].descending",
		"sorts[1].sortKey", "sorts[1].descending", "date", "type" })
public interface DatumAuxiliaryFindParameters extends NodeIdsParameters, SourceIdsParameters,
		DateRangeParameters, LocalDateRangeParameters, PagingParameters, SortParameters {

	/**
	 * Get the node ID.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = "The ID of a single node. Required with `date`.")
	Long getNodeId();

	/**
	 * Get the source ID.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = "The ID of a single source to restrict the results to. A "
			+ ApiDocs.WILDCARD_PATTERN_LINK
			+ " can be used to restrict the results to only source IDs that match the pattern. "
			+ "Required with `date`, as an exact source ID.")
	String getSourceId();

	/**
	 * Get the auxiliary type.
	 *
	 * @return the value
	 */
	@Schema(description = "The " + DatumApiDocs.AUXILIARY_TYPE_LINK + " to list.",
			allowableValues = { "Annotation", "Flag", "Mark", "Note", "Reset" }, defaultValue = "Reset")
	String getDatumAuxiliaryType();

	/**
	 * Get the metadata filter.
	 *
	 * @return the value
	 */
	@Schema(description = "An optional " + ApiDocs.METADATA_FILTER_LINK + " to limit the results to.")
	String getMetadataFilter();

	/**
	 * Get the without total results count flag.
	 *
	 * @return the value
	 */
	@Schema(description = """
			If `true` then a page of results, when `max` is given, does **not** include a
			`totalResults` value, so the query runs faster. To get every page of results, request
			pages until one has fewer than the requested `max` results.""")
	Boolean getWithoutTotalResultsCount();

	/**
	 * Get the first sort key.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = ApiDocs.SORT_KEY_DESCRIPTION + " " + ApiDocs.SORT_NOTE,
			allowableValues = { "created", "node", "source", "stream", "time" })
	String getSort0Key();

	/**
	 * Get the second sort key.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = "A second property name to sort the results by, after `sorts[0].sortKey`.",
			allowableValues = { "created", "node", "source", "stream", "time" })
	String getSort1Key();

	/**
	 * Get the event date of a single record.
	 *
	 * @return the value
	 */
	@Schema(description = "To view a single record instead of a list, its event date, "
			+ DatumApiDocs.EVENT_DATE_FORM)
	String getDate();

	/**
	 * Get the type of a single record.
	 *
	 * @return the value
	 */
	@Schema(description = "The " + DatumApiDocs.AUXILIARY_TYPE_LINK
			+ " of the record to view. Used only with `date`: a list uses `datumAuxiliaryType`.",
			allowableValues = { "Annotation", "Flag", "Mark", "Note", "Reset" }, defaultValue = "Reset")
	String getType();

}
