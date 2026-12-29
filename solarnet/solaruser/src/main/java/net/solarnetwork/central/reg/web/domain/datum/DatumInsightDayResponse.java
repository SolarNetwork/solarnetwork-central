/* ==================================================================
 * DatumInsightDayResponse.java - 29/12/2026 7:10:00 pm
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
 * Counts of the datum activity of a source on one day.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "DatumInsightDay", description = "The activity of one source of a node on one day.")
@JsonPropertyOrder({ "ts", "nodeId", "sourceId", "datumTotalCount", "datumCount",
		"datumFifteenMinuteCount", "datumHourlyCount", "datumDailyCount", "datumPropertyPostedCount",
		"datumQueryCount" })
public interface DatumInsightDayResponse {

	/**
	 * Get the day.
	 *
	 * @return the value
	 */
	@Schema(description = "The start of the day in the time zone of the node, "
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
	@Schema(description = "The sum of `datumCount` and the counts of aggregates.", example = "1561")
	Long getDatumTotalCount();

	/**
	 * Get the raw datum count.
	 *
	 * @return the value
	 */
	@Schema(description = "The number of datum of that day in SolarNetwork, not including aggregates.",
			example = "1440")
	Long getDatumCount();

	/**
	 * Get the 15 minute aggregate count.
	 *
	 * @return the value
	 */
	@Schema(description = "The number of 15 minute aggregate datum.", example = "96")
	Long getDatumFifteenMinuteCount();

	/**
	 * Get the hourly aggregate count.
	 *
	 * @return the value
	 */
	@Schema(description = "The number of hourly aggregate datum.", example = "24")
	Long getDatumHourlyCount();

	/**
	 * Get the daily aggregate count.
	 *
	 * @return the value
	 */
	@Schema(description = "The number of daily aggregate datum: `1`, or `0` if the day has none.",
			example = "1")
	Integer getDatumDailyCount();

	/**
	 * Get the posted property count.
	 *
	 * @return the value
	 */
	@Schema(description = "The number of datum properties posted to SolarNetwork that day.",
			example = "4320")
	Long getDatumPropertyPostedCount();

	/**
	 * Get the queried datum count.
	 *
	 * @return the value
	 */
	@Schema(description = "The number of datum returned by queries that day.", example = "288")
	Long getDatumQueryCount();

}
