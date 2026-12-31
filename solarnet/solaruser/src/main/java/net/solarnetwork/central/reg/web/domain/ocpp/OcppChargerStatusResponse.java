/* ==================================================================
 * OcppChargerStatusResponse.java - 31/12/2026 5:20:00 pm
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

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;

/**
 * The connection of a charger to SolarNetwork.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "OcppChargerStatus", description = "The connection of a charger to SolarNetwork.")
@JsonPropertyOrder({ "created", "userId", "chargePointId", "connectedTo", "sessionId", "connectedDate" })
public interface OcppChargerStatusResponse {

	/**
	 * Get the created.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the status was created, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-31 02:30:00.123456Z")
	String getCreated();

	/**
	 * Get the user ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the account that owns the charger.", example = "123")
	Long getUserId();

	/**
	 * Get the charge point ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the charger.", example = "2")
	Long getChargePointId();

	/**
	 * Get the connected to.
	 *
	 * @return the value
	 */
	@Schema(description = """
			An identifier of the SolarNetwork server that the charger is connected to. Left out if the
			charger is not connected.""", example = "70cc0964")
	String getConnectedTo();

	/**
	 * Get the session ID.
	 *
	 * @return the value
	 */
	@Schema(description = """
			An identifier of the connection. Left out if the charger is not connected.""",
			example = "883c009d-420d-4ff0-72bb-b6c54b3a09c3")
	String getSessionId();

	/**
	 * Get the connected date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the charger connected, or disconnected if it is not connected, "
			+ UserApiDocs.TIMESTAMP_FORM + ".", example = "2026-12-31 02:30:18.553223Z")
	String getConnectedDate();

}
