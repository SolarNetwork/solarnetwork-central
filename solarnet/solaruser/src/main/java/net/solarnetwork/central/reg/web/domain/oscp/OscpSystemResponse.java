/* ==================================================================
 * OscpSystemResponse.java - 1/01/2027 11:30:00 am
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

import java.util.Map;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.oscp.domain.RegistrationStatus;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;

/**
 * A capacity provider or capacity optimizer: an external system that
 * SolarNetwork exchanges OSCP messages with.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "OscpSystem", description = """
		A capacity provider or capacity optimizer: an external system that SolarNetwork exchanges
		OSCP messages with.""")
@JsonPropertyOrder({ "userId", "configId", "created", "modified", "enabled", "name", "token", "baseUrl",
		"oscpVersion", "flexibilityProviderId", "registrationStatus", "settings", "heartbeatDate",
		"offlineDate", "serviceProps" })
public interface OscpSystemResponse {

	/**
	 * Get the user ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the account that owns it.", example = "123")
	Long getUserId();

	/**
	 * Get the configuration ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the system.", example = "1")
	Long getConfigId();

	/**
	 * Get the created.
	 *
	 * @return the value
	 */
	@Schema(description = "The date it was created, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-31 02:30:00.123456Z")
	String getCreated();

	/**
	 * Get the modified.
	 *
	 * @return the value
	 */
	@Schema(description = "The date it was last saved, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-31 02:30:00.123456Z")
	String getModified();

	/**
	 * Get the enabled flag.
	 *
	 * @return the value
	 */
	@Schema(description = "`true` if it can be used.", example = "true")
	Boolean getEnabled();

	/**
	 * Get the name.
	 *
	 * @return the value
	 */
	@Schema(description = "The name, for display.", example = "Lines Co.")
	String getName();

	/**
	 * Get the token.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The token that the system authenticates with in SolarNetwork. It is only in the response
			that creates the system.""",
			example = "EL+47CQHeIXjoNiGmUOnDa1gpEf9+WD50R9ax4hOkBbc2S2rmPNyYoSvcwWM1oAO")
	String getToken();

	/**
	 * Get the base URL.
	 *
	 * @return the value
	 */
	@Schema(description = "The URL of the OSCP API of the system.",
			example = "https://oscp.example.com/oscp/2.0")
	String getBaseUrl();

	/**
	 * Get the OSCP version.
	 *
	 * @return the value
	 */
	@Schema(description = "The OSCP version that the system uses.", example = "2.0")
	String getOscpVersion();

	/**
	 * Get the flexibility provider ID.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The ID of the token that the system authenticates with in SolarNetwork.""", example = "2")
	Long getFlexibilityProviderId();

	/**
	 * Get the registration status.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The registration status. The system must be `Registered` to exchange messages.""",
			example = "Registered")
	RegistrationStatus getRegistrationStatus();

	/**
	 * Get the settings.
	 *
	 * @return the value
	 */
	@Schema(description = "What the system asked for in its OSCP handshake.")
	OscpSystemSettingsResponse getSettings();

	/**
	 * Get the heartbeat date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date of the last heartbeat sent to the system, "
			+ UserApiDocs.TIMESTAMP_FORM + ", if there was one.",
			example = "2026-12-31 02:30:00.123456Z")
	String getHeartbeatDate();

	/**
	 * Get the offline date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date from which the system counts as offline, which it gave in its last heartbeat, "
			+ UserApiDocs.TIMESTAMP_FORM + ", if there was one.",
			example = "2026-12-31 02:30:00.123456Z")
	String getOfflineDate();

	/**
	 * Get the service properties.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The extra settings, if there are any. The OAuth client secret is left out.""",
			example = "{\"oauth-client-id\":\"client-123\",\"oauth-token-url\":\"https://auth.example.com/oauth2/token\"}")
	Map<String, Object> getServiceProps();

}
