/* ==================================================================
 * DatumInsightStatisticsResponse.java - 29/12/2026 7:10:00 pm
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

import java.util.List;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Statistics of the datum of an account.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "DatumInsightStatistics", description = "Statistics of the datum of an account.")
@JsonPropertyOrder({ "counts", "accumulative", "accumulativeTotalDatumCount",
		"accumulativeTotalDatumDailyCount", "accumulativeTotalDatumFifteenMinuteCount",
		"accumulativeTotalDatumHourlyCount", "accumulativeTotalDatumMonthlyCount",
		"accumulativeTotalDatumTotalCount", "activeNodeCount", "activeSourceCount", "nodeCount",
		"sourceCount" })
public interface DatumInsightStatisticsResponse {

	/**
	 * Get the daily counts.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The activity of each node and source on each of the last 30 days, the most recent day
			first, then in order of node and source.""")
	List<DatumInsightDayResponse> getCounts();

	/**
	 * Get the accumulative counts.
	 *
	 * @return the value
	 */
	@Schema(description = "The number of datum stored for each node and source, in order of node and source.")
	List<DatumInsightTotalResponse> getAccumulative();

	/**
	 * Get the total raw datum count.
	 *
	 * @return the value
	 */
	@Schema(description = "The number of datum stored, not including aggregates.", example = "100000")
	Long getAccumulativeTotalDatumCount();

	/**
	 * Get the total daily aggregate count.
	 *
	 * @return the value
	 */
	@Schema(description = "The number of daily aggregate datum stored.", example = "100")
	Long getAccumulativeTotalDatumDailyCount();

	/**
	 * Get the total 15 minute aggregate count.
	 *
	 * @return the value
	 */
	@Schema(description = "The number of 15 minute aggregate datum stored.", example = "9600")
	Long getAccumulativeTotalDatumFifteenMinuteCount();

	/**
	 * Get the total hourly aggregate count.
	 *
	 * @return the value
	 */
	@Schema(description = "The number of hourly aggregate datum stored.", example = "2400")
	Long getAccumulativeTotalDatumHourlyCount();

	/**
	 * Get the total monthly aggregate count.
	 *
	 * @return the value
	 */
	@Schema(description = "The number of monthly aggregate datum stored.", example = "4")
	Integer getAccumulativeTotalDatumMonthlyCount();

	/**
	 * Get the total count.
	 *
	 * @return the value
	 */
	@Schema(description = "The sum of the other `accumulativeTotal` counts.", example = "112104")
	Long getAccumulativeTotalDatumTotalCount();

	/**
	 * Get the active node count.
	 *
	 * @return the value
	 */
	@Schema(description = "The number of nodes with activity in the last 30 days.", example = "1")
	Integer getActiveNodeCount();

	/**
	 * Get the active source count.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The number of sources with activity in the last 30 days. The same source ID on two nodes
			counts as two.""", example = "1")
	Integer getActiveSourceCount();

	/**
	 * Get the node count.
	 *
	 * @return the value
	 */
	@Schema(description = "The number of nodes that have posted datum.", example = "1")
	Integer getNodeCount();

	/**
	 * Get the source count.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The number of sources that have posted datum. The same source ID on two nodes counts as
			two.""", example = "1")
	Integer getSourceCount();

}
