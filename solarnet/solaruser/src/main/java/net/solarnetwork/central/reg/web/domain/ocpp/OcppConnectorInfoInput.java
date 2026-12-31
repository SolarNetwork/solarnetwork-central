/* ==================================================================
 * OcppConnectorInfoInput.java - 31/12/2026 5:06:00 pm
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

import java.time.Instant;
import org.jspecify.annotations.Nullable;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import net.solarnetwork.ocpp.domain.ChargePointErrorCode;
import net.solarnetwork.ocpp.domain.ChargePointStatus;
import net.solarnetwork.ocpp.domain.StatusNotification;

/**
 * The state of an OCPP connector.
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("MultipleNullnessAnnotations")
@Schema(name = "OcppConnectorInfoInput", description = "The state of an OCPP connector.")
public class OcppConnectorInfoInput {

	@Schema(description = """
			The status of the connector. If left out, a new connector is `Unknown`, and an existing
			one keeps its status.""")
	private @Nullable ChargePointStatus status;

	@Schema(description = """
			The error code. If left out, an existing connector keeps its error code.""")
	private @Nullable ChargePointErrorCode errorCode;

	@Schema(description = "Any information about the status.", example = "Cable damaged")
	@Size(max = 50)
	private @Nullable String info;

	@Schema(description = """
			The date of the status, such as `2026-12-31 02:30:00Z` or `2026-12-31T02:30:00Z`. If left
			out, a new connector gets the current date, and an existing one keeps its date.""",
			example = "2026-12-31 02:30:00Z", implementation = String.class)
	private @Nullable Instant timestamp;

	@Schema(description = """
			An identifier of the vendor that the `vendorErrorCode` is from.""", example = "com.example")
	@Size(max = 255)
	private @Nullable String vendorId;

	@Schema(description = "An error code of the vendor.", example = "E42")
	@Size(max = 50)
	private @Nullable String vendorErrorCode;

	/**
	 * Constructor.
	 */
	public OcppConnectorInfoInput() {
		super();
	}

	/**
	 * Create a status notification from this input.
	 *
	 * @return the new instance, never {@code null}
	 */
	public StatusNotification toStatusNotification() {
		// @formatter:off
		return StatusNotification.builder()
				.withStatus(status)
				.withErrorCode(errorCode)
				.withInfo(info)
				.withTimestamp(timestamp)
				.withVendorId(vendorId)
				.withVendorErrorCode(vendorErrorCode)
				.build();
		// @formatter:on
	}

	/**
	 * Get the status.
	 *
	 * @return the status
	 */
	public final @Nullable ChargePointStatus getStatus() {
		return status;
	}

	/**
	 * Set the status.
	 *
	 * @param status
	 *        the status to set
	 */
	public final void setStatus(@Nullable ChargePointStatus status) {
		this.status = status;
	}

	/**
	 * Get the error code.
	 *
	 * @return the error code
	 */
	public final @Nullable ChargePointErrorCode getErrorCode() {
		return errorCode;
	}

	/**
	 * Set the error code.
	 *
	 * @param errorCode
	 *        the error code to set
	 */
	public final void setErrorCode(@Nullable ChargePointErrorCode errorCode) {
		this.errorCode = errorCode;
	}

	/**
	 * Get the info.
	 *
	 * @return the info
	 */
	public final @Nullable String getInfo() {
		return info;
	}

	/**
	 * Set the info.
	 *
	 * @param info
	 *        the info to set
	 */
	public final void setInfo(@Nullable String info) {
		this.info = info;
	}

	/**
	 * Get the timestamp.
	 *
	 * @return the timestamp
	 */
	public final @Nullable Instant getTimestamp() {
		return timestamp;
	}

	/**
	 * Set the timestamp.
	 *
	 * @param timestamp
	 *        the timestamp to set
	 */
	public final void setTimestamp(@Nullable Instant timestamp) {
		this.timestamp = timestamp;
	}

	/**
	 * Get the vendor ID.
	 *
	 * @return the vendor ID
	 */
	public final @Nullable String getVendorId() {
		return vendorId;
	}

	/**
	 * Set the vendor ID.
	 *
	 * @param vendorId
	 *        the vendor ID to set
	 */
	public final void setVendorId(@Nullable String vendorId) {
		this.vendorId = vendorId;
	}

	/**
	 * Get the vendor error code.
	 *
	 * @return the vendor error code
	 */
	public final @Nullable String getVendorErrorCode() {
		return vendorErrorCode;
	}

	/**
	 * Set the vendor error code.
	 *
	 * @param vendorErrorCode
	 *        the vendor error code to set
	 */
	public final void setVendorErrorCode(@Nullable String vendorErrorCode) {
		this.vendorErrorCode = vendorErrorCode;
	}

}
