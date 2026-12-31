/* ==================================================================
 * OscpSystemSettingsResponse.java - 1/01/2027 11:30:00 am
 *
 * Copyright 2027 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.reg.web.domain.oscp;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.oscp.domain.MeasurementStyle;

/**
 * What a system asked SolarNetwork for in its OSCP handshake. It is empty until
 * then.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "OscpSystemSettings", description = """
		What a system asked SolarNetwork for in its OSCP handshake. It is empty until then.""")
@JsonPropertyOrder({ "heartbeatSeconds", "measurementStyles" })
public interface OscpSystemSettingsResponse {

	/**
	 * Get the heartbeat seconds.
	 *
	 * @return the value
	 */
	@Schema(description = "How often to send a heartbeat to the system, in seconds.", example = "60")
	Integer getHeartbeatSeconds();

	/**
	 * Get the measurement styles.
	 *
	 * @return the value
	 */
	@Schema(description = "The kinds of measurements to send to the system.",
			example = "[\"Continuous\"]")
	MeasurementStyle[] getMeasurementStyles();

}
