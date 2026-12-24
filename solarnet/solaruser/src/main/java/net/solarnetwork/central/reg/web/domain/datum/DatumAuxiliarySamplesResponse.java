/* ==================================================================
 * DatumAuxiliarySamplesResponse.java - 25/12/2026 7:03:23 am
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

import java.util.Map;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * The samples of a datum auxiliary record, in a request or response.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "DatumAuxiliarySamples",
		description = "The property values on one side of a datum auxiliary record's event date.")
public interface DatumAuxiliarySamplesResponse {

	/**
	 * Get the accumulating property values.
	 *
	 * @return the values
	 */
	@Schema(description = "The accumulating property values, such as meter readings, by property name.",
			example = "{\"wattHours\":5632000}")
	Map<String, Number> getA();

}
