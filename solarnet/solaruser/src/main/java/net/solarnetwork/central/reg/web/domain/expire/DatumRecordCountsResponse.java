/* ==================================================================
 * DatumRecordCountsResponse.java - 27/12/2026 8:20:00 am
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

package net.solarnetwork.central.reg.web.domain.expire;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;

/**
 * Counts of datum.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "DatumRecordCounts", description = "The numbers of datum that would be deleted.")
@JsonPropertyOrder({ "date", "datumTotalCount", "datumCount", "datumFifteenMinuteCount",
		"datumHourlyCount", "datumDailyCount", "datumMonthlyCount" })
public interface DatumRecordCountsResponse {

	/**
	 * Get the date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date of the counts, " + UserApiDocs.TIMESTAMP_FORM + """
			. For an expire policy this is the start of the current day.""",
			example = "2026-12-26 11:00:00Z")
	String getDate();

	/**
	 * Get the total count.
	 *
	 * @return the value
	 */
	@Schema(description = "The sum of all the other counts.", example = "1346")
	long getDatumTotalCount();

	/**
	 * Get the raw datum count.
	 *
	 * @return the value
	 */
	@Schema(description = "The number of datum, not including aggregates.", example = "819")
	Long getDatumCount();

	/**
	 * Get the 15 minute aggregate count.
	 *
	 * @return the value
	 */
	@Schema(description = "The number of 15 minute aggregate datum.", example = "275")
	Long getDatumFifteenMinuteCount();

	/**
	 * Get the hourly aggregate count.
	 *
	 * @return the value
	 */
	@Schema(description = "The number of hourly aggregate datum.", example = "188")
	Long getDatumHourlyCount();

	/**
	 * Get the daily aggregate count.
	 *
	 * @return the value
	 */
	@Schema(description = "The number of daily aggregate datum.", example = "52")
	Integer getDatumDailyCount();

	/**
	 * Get the monthly aggregate count.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The number of monthly aggregate datum. Only whole months are deleted.""", example = "12")
	Integer getDatumMonthlyCount();

}
