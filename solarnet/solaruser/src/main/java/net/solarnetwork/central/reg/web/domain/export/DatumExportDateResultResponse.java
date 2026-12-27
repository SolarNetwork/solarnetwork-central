/* ==================================================================
 * DatumExportDateResultResponse.java - 27/12/2026 10:00:00 pm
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

package net.solarnetwork.central.reg.web.domain.export;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.web.domain.ResultResponse;

/**
 * A response with the date an export continues from.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "DatumExportDateResult", description = """
		A response whose `data` is the date a scheduled export continues from.""")
@JsonPropertyOrder({ "success", "code", "message", "data" })
public interface DatumExportDateResultResponse extends ResultResponse {

	/**
	 * Get the data.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The date, in `yyyy-MM-dd HH:mm:ss` form in the time zone of the account.""",
			example = "2026-12-01 00:00:00")
	String getData();

}
