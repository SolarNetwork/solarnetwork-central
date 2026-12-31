/* ==================================================================
 * OcppChargerActionStatusResponse.java - 31/12/2026 5:21:00 pm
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
 * The last OCPP message of one kind from a charger.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "OcppChargerActionStatus",
		description = "The last OCPP message of one kind from a charger.")
@JsonPropertyOrder({ "created", "userId", "chargePointId", "evseId", "connectorId", "action",
		"messageId", "ts" })
public interface OcppChargerActionStatusResponse {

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
	 * Get the EVSE ID.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The ID of the EVSE that the connector belongs to, for OCPP 2. It is `0` for OCPP 1.6, or
			for a message about the charger as a whole.""", example = "0")
	Integer getEvseId();

	/**
	 * Get the connector ID.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The number of the connector, or `0` for a message about the charger, or EVSE, as a
			whole.""", example = "1")
	Integer getConnectorId();

	/**
	 * Get the action.
	 *
	 * @return the value
	 */
	@Schema(description = "The name of the OCPP message.", example = "MeterValues")
	String getAction();

	/**
	 * Get the message ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the message.", example = "c07f5685-5d30-4bac-95c6-523cdc80fbbb")
	String getMessageId();

	/**
	 * Get the ts.
	 *
	 * @return the value
	 */
	@Schema(description = "The date of the message, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-31 02:30:26.454872Z")
	String getTs();

}
