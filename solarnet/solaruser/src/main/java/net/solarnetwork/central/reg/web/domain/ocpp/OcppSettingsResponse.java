/* ==================================================================
 * OcppSettingsResponse.java - 31/12/2026 5:14:00 pm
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
 * OCPP settings of an account, for all chargers without settings of their own.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "OcppSettings", description = """
		OCPP settings of an account, for all chargers without settings of their own.""")
@JsonPropertyOrder({ "userId", "created", "hid", "publishToSolarIn", "publishToSolarFlux",
		"sourceIdTemplate" })
public interface OcppSettingsResponse {

	/**
	 * Get the user ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the account that owns the settings.", example = "123")
	Long getUserId();

	/**
	 * Get the created.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the settings were created, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-31 02:30:00.123456Z")
	String getCreated();

	/**
	 * Get the hid.
	 *
	 * @return the value
	 */
	@Schema(description = """
			A generated ID, to use in the URL that chargers connect to. It is made with the settings,
			and does not change when they are updated.""", example = "SkB8NBq3")
	String getHid();

	/**
	 * Get the publish to solar in flag.
	 *
	 * @return the value
	 */
	@Schema(description = OcppApiDocs.PUBLISH_SOLARIN, example = "true")
	Boolean getPublishToSolarIn();

	/**
	 * Get the publish to solar flux flag.
	 *
	 * @return the value
	 */
	@Schema(description = OcppApiDocs.PUBLISH_SOLARFLUX, example = "true")
	Boolean getPublishToSolarFlux();

	/**
	 * Get the source ID template.
	 *
	 * @return the value
	 */
	@Schema(description = OcppApiDocs.SOURCE_ID_TEMPLATE,
			example = "/ocpp/cp/{chargerIdentifier}/{connectorId}/{location}")
	String getSourceIdTemplate();

}
