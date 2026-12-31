/* ==================================================================
 * OcppChargerInfoResponse.java - 31/12/2026 5:11:00 pm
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

/**
 * Details of an OCPP charger. Those without a value are left out.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "OcppChargerInfo", description = """
		Details of an OCPP charger. Those without a value are left out.""")
@JsonPropertyOrder({ "id", "chargePointVendor", "chargePointModel", "chargePointSerialNumber",
		"chargeBoxSerialNumber", "firmwareVersion", "iccid", "imsi", "meterType", "meterSerialNumber" })
public interface OcppChargerInfoResponse {

	/**
	 * Get the ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The identifier of the charger, which it uses to connect.", example = "CP0001")
	String getId();

	/**
	 * Get the charge point vendor.
	 *
	 * @return the value
	 */
	@Schema(description = "The vendor of the charger.", example = "SolarNetwork")
	String getChargePointVendor();

	/**
	 * Get the charge point model.
	 *
	 * @return the value
	 */
	@Schema(description = "The model of the charger.", example = "SolarNode")
	String getChargePointModel();

	/**
	 * Get the charge point serial number.
	 *
	 * @return the value
	 */
	@Schema(description = "The serial number of the charger.", example = "ABC123XYZ")
	String getChargePointSerialNumber();

	/**
	 * Get the charge box serial number.
	 *
	 * @return the value
	 */
	@Schema(description = "The serial number of the charge box.", example = "BOX123XYZ")
	String getChargeBoxSerialNumber();

	/**
	 * Get the firmware version.
	 *
	 * @return the value
	 */
	@Schema(description = "The firmware version of the charger.", example = "1.2.3")
	String getFirmwareVersion();

	/**
	 * Get the ICCID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ICCID of the SIM card of the charger.", example = "8964050087216702354")
	String getIccid();

	/**
	 * Get the IMSI.
	 *
	 * @return the value
	 */
	@Schema(description = "The IMSI of the SIM card of the charger.", example = "530011234567890")
	String getImsi();

	/**
	 * Get the meter type.
	 *
	 * @return the value
	 */
	@Schema(description = "The type of the main meter of the charger.", example = "AC")
	String getMeterType();

	/**
	 * Get the meter serial number.
	 *
	 * @return the value
	 */
	@Schema(description = "The serial number of the main meter of the charger.", example = "MTR123XYZ")
	String getMeterSerialNumber();

}
