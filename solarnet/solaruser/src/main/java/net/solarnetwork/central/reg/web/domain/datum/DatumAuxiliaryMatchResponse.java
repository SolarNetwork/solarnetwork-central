/* ==================================================================
 * DatumAuxiliaryMatchResponse.java - 25/12/2026 7:03:23 am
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

/**
 * A datum auxiliary record in a list.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "DatumAuxiliaryMatch",
		description = "A datum auxiliary record, with its event date in the node's local time zone.")
@JsonPropertyOrder({ "created", "nodeId", "sourceId", "type", "localDate", "localTime", "updated",
		"notes", "final", "start", "meta" })
public interface DatumAuxiliaryMatchResponse extends DatumAuxiliaryResponse {

	/**
	 * Get the local event date.
	 *
	 * @return the value
	 */
	@Schema(description = "The event date, in `yyyy-MM-dd` form in the node's local time zone.",
			example = "2026-12-24")
	String getLocalDate();

	/**
	 * Get the local event time.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The event time, in `HH:mm:ss.SSSSSS` form in the node's local time zone, without the fraction
			of a second when it is zero.""", example = "15:30:00")
	String getLocalTime();

}
