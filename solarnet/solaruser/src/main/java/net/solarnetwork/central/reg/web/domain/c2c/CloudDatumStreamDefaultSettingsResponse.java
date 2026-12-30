/* ==================================================================
 * CloudDatumStreamDefaultSettingsResponse.java - 31/12/2026 8:00:00 am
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

package net.solarnetwork.central.reg.web.domain.c2c;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * The default settings of cloud datum streams.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "CloudDatumStreamDefaultSettings", description = """
		The settings used when neither the account nor a cloud datum stream has any.""")
@JsonPropertyOrder({ "publishToSolarIn", "publishToSolarFlux" })
public interface CloudDatumStreamDefaultSettingsResponse {

	/**
	 * Get the "publish to SolarIn" flag.
	 *
	 * @return the value
	 */
	@Schema(description = "`true` if collected datum are saved in SolarNetwork.", example = "true")
	Boolean getPublishToSolarIn();

	/**
	 * Get the "publish to SolarFlux" flag.
	 *
	 * @return the value
	 */
	@Schema(description = "`true` if collected datum are published to SolarFlux.", example = "false")
	Boolean getPublishToSolarFlux();

}
