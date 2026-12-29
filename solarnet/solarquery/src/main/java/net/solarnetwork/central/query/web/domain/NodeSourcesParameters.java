/* ==================================================================
 * NodeSourcesParameters.java - 16/12/2026 6:10:16 pm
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
import net.solarnetwork.central.web.domain.LocalDateRangeParameters;
import net.solarnetwork.central.web.domain.NodeIdsParameters;
import net.solarnetwork.central.web.domain.PropertyNamesParameters;
import net.solarnetwork.central.web.domain.SourceIdsParameters;
import net.solarnetwork.central.web.domain.StreamAliasParameters;

/**
 * The query parameters of the node sources method.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.1
 */
@JsonPropertyOrder({ "nodeId", "nodeIds", "sourceId", "sourceIds", "startDate", "endDate",
		"localStartDate", "localEndDate", "metadataFilter", "propertyName", "propertyNames",
		"instantaneousPropertyName", "instantaneousPropertyNames", "accumulatingPropertyName",
		"accumulatingPropertyNames", "statusPropertyName", "statusPropertyNames",
		"includeStreamAliases" })
public interface NodeSourcesParameters extends NodeIdsParameters, SourceIdsParameters,
		DateRangeParameters, LocalDateRangeParameters, PropertyNamesParameters, StreamAliasParameters {

	/**
	 * Get the source ID.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = "A source ID " + ApiDocs.WILDCARD_PATTERN_LINK + " to limit the results to.")
	String getSourceId();

	/**
	 * Get the source IDs.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = "A list of source ID patterns to limit the results to. " + ApiDocs.LIST_FORMS)
	String[] getSourceIds();

	/**
	 * Get the start date.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = "A minimum date, " + ApiDocs.DATE_FORMS
			+ ", that a source must have datum after. The date must be provided in the UTC time zone.")
	String getStartDate();

	/**
	 * Get the end date.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = "A maximum date, " + ApiDocs.DATE_FORMS
			+ ", that a source must have datum before. The date must be provided in the UTC time zone.")
	String getEndDate();

	/**
	 * Get the local start date.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = "A minimum date, " + ApiDocs.DATE_FORMS
			+ ", that a source must have datum after. The date is"
			+ " interpreted in the time zone of the node.")
	String getLocalStartDate();

	/**
	 * Get the local end date.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = "A maximum date, " + ApiDocs.DATE_FORMS
			+ ", that a source must have datum before. The date "
			+ "is interpreted in the time zone of the node.")
	String getLocalEndDate();

	/**
	 * Get the metadata filter.
	 *
	 * @return the value
	 */
	@Schema(description = "A datum stream " + ApiDocs.METADATA_FILTER_LINK + " to limit the results to. "
			+ ApiDocs.METADATA_FILTER_NOTE)
	String getMetadataFilter();

	/**
	 * Get the property name.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = "A datum property name that a source must include "
			+ "(instantaneous, accumulating, or status).")
	String getPropertyName();

	/**
	 * Get the property names.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = "A list of datum property names that a source must "
			+ "include at least one of (instantaneous, " + "accumulating, or status). "
			+ ApiDocs.LIST_FORMS)
	String[] getPropertyNames();

	/**
	 * Get the instantaneous property name.
	 *
	 * @return the value
	 */
	@Schema(description = "A datum instantaneous property name that a source must include.")
	String getInstantaneousPropertyName();

	/**
	 * Get the instantaneous property names.
	 *
	 * @return the value
	 */
	@Schema(description = "A list of datum instantaneous property names that "
			+ "a source must include at least one of. " + ApiDocs.LIST_FORMS)
	String[] getInstantaneousPropertyNames();

	/**
	 * Get the accumulating property name.
	 *
	 * @return the value
	 */
	@Schema(description = "A datum accumulating property name that a source must include.")
	String getAccumulatingPropertyName();

	/**
	 * Get the accumulating property names.
	 *
	 * @return the value
	 */
	@Schema(description = "A list of datum accumulating property names that a"
			+ " source must include at least one of. " + ApiDocs.LIST_FORMS)
	String[] getAccumulatingPropertyNames();

	/**
	 * Get the status property name.
	 *
	 * @return the value
	 */
	@Schema(description = "A datum status property name that a source must include.")
	String getStatusPropertyName();

	/**
	 * Get the status property names.
	 *
	 * @return the value
	 */
	@Schema(description = "A list of datum status property names that a "
			+ "source must include at least one of. " + ApiDocs.LIST_FORMS)
	String[] getStatusPropertyNames();

}
