/* ==================================================================
 * ReportableIntervalParameters.java - 16/12/2026 6:10:14 pm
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

/**
 * The query parameters of the reportable interval method.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@JsonPropertyOrder({ "nodeId", "sourceId", "startDate", "endDate", "localStartDate", "localEndDate" })
public interface ReportableIntervalParameters extends DateRangeParameters, LocalDateRangeParameters {

	/**
	 * Get the node ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The node ID to get the interval for.",
			requiredMode = Schema.RequiredMode.REQUIRED)
	Long getNodeId();

	/**
	 * Get the source ID.
	 *
	 * @return the value
	 */
	@Schema(description = "An optional source ID to limit the result to. If "
			+ "not provided, the interval covers all the node's " + "data.")
	String getSourceId();

	/**
	 * Get the start date.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = "An optional minimum date, " + ApiDocs.DATE_FORMS
			+ ", to restrict the time range to. If not provided, "
			+ "the earliest date of the data is used. The date "
			+ "must be provided in the UTC time zone.")
	String getStartDate();

	/**
	 * Get the end date.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = "An optional maximum date, " + ApiDocs.DATE_FORMS
			+ ", to restrict the time range to. If not provided, "
			+ "the latest date of the data is used. The date must"
			+ " be provided in the UTC time zone.")
	String getEndDate();

	/**
	 * Get the local start date.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = "An optional minimum date, " + ApiDocs.DATE_FORMS
			+ ", to restrict the time range to. If not provided, "
			+ "the earliest date of the data is used. The date is"
			+ " interpreted in the time zone of the node.")
	String getLocalStartDate();

	/**
	 * Get the local end date.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = "An optional maximum date, " + ApiDocs.DATE_FORMS
			+ ", to restrict the time range to. If not provided, "
			+ "the latest date of the data is used. The date is "
			+ "interpreted in the time zone of the node.")
	String getLocalEndDate();

}
