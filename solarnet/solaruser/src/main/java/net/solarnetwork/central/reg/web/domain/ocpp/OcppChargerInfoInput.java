/* ==================================================================
 * OcppChargerInfoInput.java - 31/12/2026 5:02:00 pm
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

import org.jspecify.annotations.Nullable;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import net.solarnetwork.ocpp.domain.ChargePointInfo;

/**
 * Details of an OCPP charger.
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("MultipleNullnessAnnotations")
@Schema(name = "OcppChargerInfoInput", description = "Details of an OCPP charger.")
public class OcppChargerInfoInput {

	@Schema(description = """
			The identifier of the charger, which it uses to connect. It must be unique within the
			account.""", example = "CP0001")
	@NotBlank
	@Size(max = 48)
	private @Nullable String id;

	@Schema(description = "The vendor of the charger.", example = "SolarNetwork")
	@NotNull
	@Size(max = 20)
	private @Nullable String chargePointVendor;

	@Schema(description = "The model of the charger.", example = "SolarNode")
	@NotNull
	@Size(max = 20)
	private @Nullable String chargePointModel;

	@Schema(description = "The serial number of the charger.", example = "ABC123XYZ")
	@Size(max = 25)
	private @Nullable String chargePointSerialNumber;

	@Schema(description = "The serial number of the charge box.", example = "BOX123XYZ")
	@Size(max = 25)
	private @Nullable String chargeBoxSerialNumber;

	@Schema(description = "The firmware version of the charger.", example = "1.2.3")
	@Size(max = 50)
	private @Nullable String firmwareVersion;

	@Schema(description = "The ICCID of the SIM card of the charger.", example = "8964050087216702354")
	@Size(max = 20)
	private @Nullable String iccid;

	@Schema(description = "The IMSI of the SIM card of the charger.", example = "530011234567890")
	@Size(max = 20)
	private @Nullable String imsi;

	@Schema(description = "The type of the main meter of the charger.", example = "AC")
	@Size(max = 25)
	private @Nullable String meterType;

	@Schema(description = "The serial number of the main meter of the charger.", example = "MTR123XYZ")
	@Size(max = 25)
	private @Nullable String meterSerialNumber;

	/**
	 * Constructor.
	 */
	public OcppChargerInfoInput() {
		super();
	}

	/**
	 * Copy the details to a charge point.
	 *
	 * @param info
	 *        the info to copy the details to
	 */
	public void populate(ChargePointInfo info) {
		info.setId(id);
		info.setChargePointVendor(chargePointVendor);
		info.setChargePointModel(chargePointModel);
		info.setChargePointSerialNumber(chargePointSerialNumber);
		info.setChargeBoxSerialNumber(chargeBoxSerialNumber);
		info.setFirmwareVersion(firmwareVersion);
		info.setIccid(iccid);
		info.setImsi(imsi);
		info.setMeterType(meterType);
		info.setMeterSerialNumber(meterSerialNumber);
	}

	/**
	 * Get the ID.
	 *
	 * @return the ID
	 */
	public final @Nullable String getId() {
		return id;
	}

	/**
	 * Set the ID.
	 *
	 * @param id
	 *        the ID to set
	 */
	public final void setId(@Nullable String id) {
		this.id = id;
	}

	/**
	 * Get the charge point vendor.
	 *
	 * @return the charge point vendor
	 */
	public final @Nullable String getChargePointVendor() {
		return chargePointVendor;
	}

	/**
	 * Set the charge point vendor.
	 *
	 * @param chargePointVendor
	 *        the charge point vendor to set
	 */
	public final void setChargePointVendor(@Nullable String chargePointVendor) {
		this.chargePointVendor = chargePointVendor;
	}

	/**
	 * Get the charge point model.
	 *
	 * @return the charge point model
	 */
	public final @Nullable String getChargePointModel() {
		return chargePointModel;
	}

	/**
	 * Set the charge point model.
	 *
	 * @param chargePointModel
	 *        the charge point model to set
	 */
	public final void setChargePointModel(@Nullable String chargePointModel) {
		this.chargePointModel = chargePointModel;
	}

	/**
	 * Get the charge point serial number.
	 *
	 * @return the charge point serial number
	 */
	public final @Nullable String getChargePointSerialNumber() {
		return chargePointSerialNumber;
	}

	/**
	 * Set the charge point serial number.
	 *
	 * @param chargePointSerialNumber
	 *        the charge point serial number to set
	 */
	public final void setChargePointSerialNumber(@Nullable String chargePointSerialNumber) {
		this.chargePointSerialNumber = chargePointSerialNumber;
	}

	/**
	 * Get the charge box serial number.
	 *
	 * @return the charge box serial number
	 */
	public final @Nullable String getChargeBoxSerialNumber() {
		return chargeBoxSerialNumber;
	}

	/**
	 * Set the charge box serial number.
	 *
	 * @param chargeBoxSerialNumber
	 *        the charge box serial number to set
	 */
	public final void setChargeBoxSerialNumber(@Nullable String chargeBoxSerialNumber) {
		this.chargeBoxSerialNumber = chargeBoxSerialNumber;
	}

	/**
	 * Get the firmware version.
	 *
	 * @return the firmware version
	 */
	public final @Nullable String getFirmwareVersion() {
		return firmwareVersion;
	}

	/**
	 * Set the firmware version.
	 *
	 * @param firmwareVersion
	 *        the firmware version to set
	 */
	public final void setFirmwareVersion(@Nullable String firmwareVersion) {
		this.firmwareVersion = firmwareVersion;
	}

	/**
	 * Get the ICCID.
	 *
	 * @return the ICCID
	 */
	public final @Nullable String getIccid() {
		return iccid;
	}

	/**
	 * Set the ICCID.
	 *
	 * @param iccid
	 *        the ICCID to set
	 */
	public final void setIccid(@Nullable String iccid) {
		this.iccid = iccid;
	}

	/**
	 * Get the IMSI.
	 *
	 * @return the IMSI
	 */
	public final @Nullable String getImsi() {
		return imsi;
	}

	/**
	 * Set the IMSI.
	 *
	 * @param imsi
	 *        the IMSI to set
	 */
	public final void setImsi(@Nullable String imsi) {
		this.imsi = imsi;
	}

	/**
	 * Get the meter type.
	 *
	 * @return the meter type
	 */
	public final @Nullable String getMeterType() {
		return meterType;
	}

	/**
	 * Set the meter type.
	 *
	 * @param meterType
	 *        the meter type to set
	 */
	public final void setMeterType(@Nullable String meterType) {
		this.meterType = meterType;
	}

	/**
	 * Get the meter serial number.
	 *
	 * @return the meter serial number
	 */
	public final @Nullable String getMeterSerialNumber() {
		return meterSerialNumber;
	}

	/**
	 * Set the meter serial number.
	 *
	 * @param meterSerialNumber
	 *        the meter serial number to set
	 */
	public final void setMeterSerialNumber(@Nullable String meterSerialNumber) {
		this.meterSerialNumber = meterSerialNumber;
	}

}
