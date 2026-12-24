/* ==================================================================
 * StaleAggregateDatumResponse.java - 25/12/2026 7:03:23 am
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
 * A stale datum aggregate period.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "StaleDatumAggregate",
		description = "An aggregate period of a datum stream that is waiting to be re-computed.")
@JsonPropertyOrder({ "nodeId", "sourceId", "startDate", "kind", "created" })
public interface StaleAggregateDatumResponse {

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
	 * Get the start date of the period.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The start of the period, in `yyyy-MM-dd HH:mm:ss'Z'` form in the UTC time zone. Days and
			months start at midnight in the node's local time zone.""", example = "2026-12-24 02:00:00Z")
	String getStartDate();

	/**
	 * Get the aggregation level.
	 *
	 * @return the value
	 */
	@Schema(description = "The aggregation level: `h` for an hour, `d` for a day, or `M` for a month.",
			allowableValues = { "h", "d", "M" }, example = "h")
	String getKind();

	/**
	 * Get the date the period was marked as stale.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the period was marked as stale, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-24 02:31:07.284913Z")
	String getCreated();

}
