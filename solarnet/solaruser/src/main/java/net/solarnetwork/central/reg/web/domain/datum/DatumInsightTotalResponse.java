/* ==================================================================
 * DatumInsightTotalResponse.java - 29/12/2026 7:10:00 pm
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
import net.solarnetwork.central.reg.web.domain.UserApiDocs;

/**
 * Counts of all the datum stored for a source.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "DatumInsightTotal", description = "The number of datum stored for one source of a node.")
@JsonPropertyOrder({ "ts", "nodeId", "sourceId", "datumTotalCount", "datumCount",
		"datumFifteenMinuteCount", "datumHourlyCount", "datumDailyCount", "datumMonthlyCount" })
public interface DatumInsightTotalResponse {

	/**
	 * Get the date.
	 *
	 * @return the value
	 */
	@Schema(description = "The start of the day the counts were made, in the time zone of the node, "
			+ UserApiDocs.TIMESTAMP_FORM + ".", example = "2026-12-28 11:00:00Z")
	String getTs();

	/**
	 * Get the node ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The node ID.", example = "123")
	Long getNodeId();

	/**
	 * Get the source ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The source ID.", example = "/meter/1")
	String getSourceId();

	/**
	 * Get the total count.
	 *
	 * @return the value
	 */
	@Schema(description = "The sum of all the other counts.", example = "112104")
	Long getDatumTotalCount();

	/**
	 * Get the raw datum count.
	 *
	 * @return the value
	 */
	@Schema(description = "The number of datum, not including aggregates.", example = "100000")
	Long getDatumCount();

	/**
	 * Get the 15 minute aggregate count.
	 *
	 * @return the value
	 */
	@Schema(description = "The number of 15 minute aggregate datum.", example = "9600")
	Long getDatumFifteenMinuteCount();

	/**
	 * Get the hourly aggregate count.
	 *
	 * @return the value
	 */
	@Schema(description = "The number of hourly aggregate datum.", example = "2400")
	Long getDatumHourlyCount();

	/**
	 * Get the daily aggregate count.
	 *
	 * @return the value
	 */
	@Schema(description = "The number of daily aggregate datum.", example = "100")
	Integer getDatumDailyCount();

	/**
	 * Get the monthly aggregate count.
	 *
	 * @return the value
	 */
	@Schema(description = "The number of monthly aggregate datum.", example = "4")
	Integer getDatumMonthlyCount();

}
