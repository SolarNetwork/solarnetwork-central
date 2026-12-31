/* ==================================================================
 * OcppChargerResponse.java - 31/12/2026 5:12:00 pm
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
import net.solarnetwork.ocpp.domain.RegistrationStatus;

/**
 * An OCPP charger, also called a charge point.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "OcppCharger", description = "An OCPP charger, also called a charge point.")
@JsonPropertyOrder({ "id", "created", "userId", "nodeId", "enabled", "registrationStatus",
		"connectorCount", "info" })
public interface OcppChargerResponse {

	/**
	 * Get the ID.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The ID of the charger. Other methods have it as `chargePointId`.""", example = "2")
	Long getId();

	/**
	 * Get the created.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the charger was created, " + UserApiDocs.TIMESTAMP_FORM + ".",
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
	 * Get the node ID.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The ID of the node that the datum of the charger are saved for.""", example = "101")
	Long getNodeId();

	/**
	 * Get the enabled flag.
	 *
	 * @return the value
	 */
	@Schema(description = "`true` if the charger can be used for charge sessions.")
	Boolean getEnabled();

	/**
	 * Get the registration status.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The registration status. A charger must be `Accepted` to be used for charge sessions.""",
			example = "Accepted")
	RegistrationStatus getRegistrationStatus();

	/**
	 * Get the connector count.
	 *
	 * @return the value
	 */
	@Schema(description = "The number of connectors of the charger.", example = "2")
	Integer getConnectorCount();

	/**
	 * Get the info.
	 *
	 * @return the value
	 */
	@Schema(description = """
			Details of the charger. A charger sends most of them when it connects.""")
	OcppChargerInfoResponse getInfo();

}
