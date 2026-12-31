/* ==================================================================
 * OcppSessionResponse.java - 31/12/2026 5:19:00 pm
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

import java.util.UUID;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;
import net.solarnetwork.ocpp.domain.ChargeSessionEndReason;

/**
 * An OCPP charge session.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "OcppSession", description = "An OCPP charge session.")
@JsonPropertyOrder({ "id", "created", "authId", "chargePointId", "evseId", "connectorId",
		"transactionId", "ended", "endReason", "endAuthId", "posted" })
public interface OcppSessionResponse {

	/**
	 * Get the ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the session.", example = "4372ced0-5555-4444-3333-fabe454cf141")
	UUID getId();

	/**
	 * Get the created.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the session started, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-31 02:30:00Z")
	String getCreated();

	/**
	 * Get the auth ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The `token` of the authorization that started the session.",
			example = "E10F2832")
	String getAuthId();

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
	 * Get the transaction ID.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The OCPP transaction ID. For OCPP 1.6 it is a number, and must be a number in OCPP
			messages.""", example = "3")
	String getTransactionId();

	/**
	 * Get the ended.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the session ended, " + UserApiDocs.TIMESTAMP_FORM
			+ ". Left out if it has not ended.", example = "2026-12-31 03:24:36Z")
	String getEnded();

	/**
	 * Get the end reason.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The reason the session ended. It is `Unknown` for one that has not ended.""",
			example = "Local")
	ChargeSessionEndReason getEndReason();

	/**
	 * Get the end auth ID.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The `token` of the authorization that ended the session, if there is one.""",
			example = "E10F2832")
	String getEndAuthId();

	/**
	 * Get the posted.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the end of the session was posted, " + UserApiDocs.TIMESTAMP_FORM
			+ ", if it was.", example = "2026-12-31 03:24:37.92Z")
	String getPosted();

}
