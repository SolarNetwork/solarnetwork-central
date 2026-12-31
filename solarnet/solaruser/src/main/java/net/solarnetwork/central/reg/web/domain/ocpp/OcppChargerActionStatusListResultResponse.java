/* ==================================================================
 * OcppChargerActionStatusListResultResponse.java - 31/12/2026 5:23:00 pm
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

package net.solarnetwork.central.reg.web.domain.ocpp;

import java.util.List;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.web.domain.ResultResponse;

/**
 * A response whose `data` is a list of charger action statuses.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "OcppChargerActionStatusListResult",
		description = "A response whose `data` is a list of charger action statuses.")
@JsonPropertyOrder({ "success", "code", "message", "data" })
public interface OcppChargerActionStatusListResultResponse extends ResultResponse {

	/**
	 * Get the data.
	 *
	 * @return the value
	 */
	@Schema(description = "The matching statuses. Left out if there are none.")
	List<OcppChargerActionStatusResponse> getData();

}
