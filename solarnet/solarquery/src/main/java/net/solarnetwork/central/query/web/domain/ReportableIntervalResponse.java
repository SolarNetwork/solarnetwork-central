/* ==================================================================
 * ReportableIntervalResponse.java - 16/12/2026 6:10:22 pm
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

/**
 * A reportable interval.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "ReportableInterval", description = "The time span of the available data.")
@JsonPropertyOrder({ "timeZone", "startDate", "startDateMillis", "endDate", "endDateMillis", "yearCount",
		"monthCount", "dayCount" })
public interface ReportableIntervalResponse {

	/**
	 * Get the time zone.
	 *
	 * @return the time zone
	 */
	@Schema(description = "The time zone of the node or location.", example = "Pacific/Auckland")
	String getTimeZone();

	/**
	 * Get the start date.
	 *
	 * @return the start date
	 */
	@Schema(description = "The start of the time span, in `yyyy-MM-dd "
			+ "HH:mm:ss` form in the `timeZone` time zone.", example = "2026-12-14 11:00:00")
	String getStartDate();

	/**
	 * Get the start date, in milliseconds.
	 *
	 * @return the start date
	 */
	@Schema(description = "The start of the time span, as a millisecond epoch.",
			example = "1797199200000")
	Long getStartDateMillis();

	/**
	 * Get the end date.
	 *
	 * @return the end date
	 */
	@Schema(description = "The end of the time span, in `yyyy-MM-dd HH:mm:ss`"
			+ " form in the `timeZone` time zone.", example = "2026-12-16 17:00:00")
	String getEndDate();

	/**
	 * Get the end date, in milliseconds.
	 *
	 * @return the end date
	 */
	@Schema(description = "The end of the time span, as a millisecond epoch.", example = "1797393600000")
	Long getEndDateMillis();

	/**
	 * Get the year count.
	 *
	 * @return the count
	 */
	@Schema(description = "The number of years the time span covers.", example = "1")
	Integer getYearCount();

	/**
	 * Get the month count.
	 *
	 * @return the count
	 */
	@Schema(description = "The number of months the time span covers.", example = "1")
	Integer getMonthCount();

	/**
	 * Get the day count.
	 *
	 * @return the count
	 */
	@Schema(description = "The number of days the time span covers.", example = "3")
	Integer getDayCount();

}
