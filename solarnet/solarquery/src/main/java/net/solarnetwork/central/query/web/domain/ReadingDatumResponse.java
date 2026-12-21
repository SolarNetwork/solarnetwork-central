/* ==================================================================
 * ReadingDatumResponse.java - 16/12/2026 6:10:19 pm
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
import net.solarnetwork.central.web.domain.DatumResponse;

/**
 * A node reading datum.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "ReadingDatum", description = """
		A node datum reading. Each accumulating property, such as `wattHours`, is the difference
		between the start and end of the reading, with `_start` and `_end` properties for the
		values of the datum found at the start and end, such as `wattHours_start` and
		`wattHours_end`. Without an aggregation, the `Difference` reading types return only the
		accumulating properties, with `endDate`, `localEndDate`, and `timeZone`; with an
		aggregation, each result is an aggregate datum with the `_start` and `_end` properties
		added.""", additionalProperties = Schema.AdditionalPropertiesValue.TRUE)
@JsonPropertyOrder({ "created", "localDate", "localTime", "nodeId", "sourceId", "tags", "timeZone",
		"endDate", "localEndDate" })
public interface ReadingDatumResponse extends DatumResponse {

	/**
	 * Get the end date.
	 *
	 * @return the end date
	 */
	@Schema(description = """
			The date of the datum used for the end of the reading, in the same form as
			`created`.""", example = "2026-12-16 00:00:00Z")
	String getEndDate();

	/**
	 * Get the local end date.
	 *
	 * @return the local end date
	 */
	@Schema(description = """
			The date of the datum used for the end of the reading, in `yyyy-MM-dd HH:mm:ss.SSS`
			form in the `timeZone` time zone, without the fraction of a second when it is
			zero.""", example = "2026-12-16 13:00:00")
	String getLocalEndDate();

	/**
	 * Get the time zone.
	 *
	 * @return the time zone
	 */
	@Schema(description = "The time zone of the node.", example = "Pacific/Auckland")
	String getTimeZone();

}
