/* ==================================================================
 * OcppConnectorResponse.java - 31/12/2026 5:16:00 pm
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
 * A connector of an OCPP charger.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "OcppConnector", description = "A connector of an OCPP charger.")
@JsonPropertyOrder({ "chargePointId", "evseId", "connectorId", "userId", "created", "info" })
public interface OcppConnectorResponse {

	/**
	 * Get the charge point ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the charger that the connector belongs to.", example = "2")
	Long getChargePointId();

	/**
	 * Get the EVSE ID.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The ID of the EVSE that the connector belongs to, or `0` for OCPP 1.6.""", example = "0")
	Integer getEvseId();

	/**
	 * Get the connector ID.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The number of the connector. The number `0` stands for the charger as a whole.""",
			example = "1")
	Integer getConnectorId();

	/**
	 * Get the user ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the account that owns the charger.", example = "123")
	Long getUserId();

	/**
	 * Get the created.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the connector was created, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-31 02:30:00.123456Z")
	String getCreated();

	/**
	 * Get the info.
	 *
	 * @return the value
	 */
	@Schema(description = "The state of the connector.")
	OcppConnectorInfoResponse getInfo();

}
