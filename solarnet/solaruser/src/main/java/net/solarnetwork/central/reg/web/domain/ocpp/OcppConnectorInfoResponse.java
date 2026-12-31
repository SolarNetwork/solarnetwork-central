/* ==================================================================
 * OcppConnectorInfoResponse.java - 31/12/2026 5:15:00 pm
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
import net.solarnetwork.ocpp.domain.ChargePointErrorCode;
import net.solarnetwork.ocpp.domain.ChargePointStatus;

/**
 * The state of an OCPP connector.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "OcppConnectorInfo", description = "The state of an OCPP connector.")
@JsonPropertyOrder({ "evseId", "connectorId", "timestamp", "status", "errorCode", "info", "vendorId",
		"vendorErrorCode" })
public interface OcppConnectorInfoResponse {

	/**
	 * Get the EVSE ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the EVSE, or `0` for OCPP 1.6.", example = "0")
	Integer getEvseId();

	/**
	 * Get the connector ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The number of the connector.", example = "1")
	Integer getConnectorId();

	/**
	 * Get the timestamp.
	 *
	 * @return the value
	 */
	@Schema(description = "The date of the status, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-31 02:30:00.123456Z")
	String getTimestamp();

	/**
	 * Get the status.
	 *
	 * @return the value
	 */
	@Schema(description = "The status of the connector.", example = "Available")
	ChargePointStatus getStatus();

	/**
	 * Get the error code.
	 *
	 * @return the value
	 */
	@Schema(description = "The error code, if there is one.", example = "NoError")
	ChargePointErrorCode getErrorCode();

	/**
	 * Get the info.
	 *
	 * @return the value
	 */
	@Schema(description = "Any information about the status.", example = "Cable damaged")
	String getInfo();

	/**
	 * Get the vendor ID.
	 *
	 * @return the value
	 */
	@Schema(description = """
			An identifier of the vendor that the `vendorErrorCode` is from.""", example = "com.example")
	String getVendorId();

	/**
	 * Get the vendor error code.
	 *
	 * @return the value
	 */
	@Schema(description = "An error code of the vendor.", example = "E42")
	String getVendorErrorCode();

}
