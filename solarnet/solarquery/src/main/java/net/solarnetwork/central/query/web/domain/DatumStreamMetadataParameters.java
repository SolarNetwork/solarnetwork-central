/* ==================================================================
 * DatumStreamMetadataParameters.java - 16/12/2026 6:10:14 pm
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
import net.solarnetwork.central.web.domain.SourceIdsParameters;
import net.solarnetwork.central.web.domain.StreamAliasParameters;
import net.solarnetwork.central.web.domain.StreamIdsParameters;

/**
 * The query parameters of the node datum stream metadata methods.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@JsonPropertyOrder({ "nodeId", "nodeIds", "sourceId", "sourceIds", "streamId", "streamIds", "startDate",
		"endDate", "localStartDate", "localEndDate", "propertyNames", "instantaneousPropertyNames",
		"accumulatingPropertyNames", "statusPropertyNames", "includeStreamAliases" })
public interface DatumStreamMetadataParameters extends NodeIdsParameters, SourceIdsParameters,
		StreamIdsParameters, DateRangeParameters, LocalDateRangeParameters, StreamAliasParameters {

	/**
	 * Get the property names.
	 *
	 * @return the value
	 */
	@Schema(description = "Only streams with any of these datum property names, of any type. "
			+ ApiDocs.LIST_FORMS)
	String[] getPropertyNames();

	/**
	 * Get the instantaneous property names.
	 *
	 * @return the value
	 */
	@Schema(description = "Only streams with any of these instantaneous datum property names. "
			+ ApiDocs.LIST_FORMS)
	String[] getInstantaneousPropertyNames();

	/**
	 * Get the accumulating property names.
	 *
	 * @return the value
	 */
	@Schema(description = "Only streams with any of these accumulating datum property names. "
			+ ApiDocs.LIST_FORMS)
	String[] getAccumulatingPropertyNames();

	/**
	 * Get the status property names.
	 *
	 * @return the value
	 */
	@Schema(description = "Only streams with any of these status datum property names. "
			+ ApiDocs.LIST_FORMS)
	String[] getStatusPropertyNames();

	/**
	 * Get the source IDs.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = "A list of source IDs to restrict the results to. "
			+ ApiDocs.WILDCARD_PATTERN_LINK + " values can be used. " + ApiDocs.LIST_FORMS)
	String[] getSourceIds();

	/**
	 * Get the start date.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = "An optional **inclusive** starting date, " + ApiDocs.DATE_FORMS
			+ ", in the UTC time zone. Only streams with datum on or after this date are returned.")
	String getStartDate();

	/**
	 * Get the end date.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = "An optional **exclusive** ending date, " + ApiDocs.DATE_FORMS
			+ ", in the UTC time zone. Only streams with datum before this date are returned.")
	String getEndDate();

	/**
	 * Get the local start date.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = "Like `startDate`, but interpreted in the time zone"
			+ " of each stream. Use either the `local*Date` or " + "`*Date` parameters, not both.")
	String getLocalStartDate();

	/**
	 * Get the local end date.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = "Like `endDate`, but interpreted in the time zone of each stream.")
	String getLocalEndDate();

}
