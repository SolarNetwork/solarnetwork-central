/* ==================================================================
 * CloudIntegrationServiceInfoResponse.java - 31/12/2026 8:00:00 am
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

import java.util.Map;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.reg.web.domain.ConfigurableServiceInfoResponse;

/**
 * A cloud integration service.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "CloudIntegrationServiceInfo", description = """
		A cloud service that SolarNetwork can connect to, with its settings.""")
@JsonPropertyOrder({ "wellKnownUrls", "id", "locale", "localizedDescription", "localizedInfoMessages",
		"localizedName", "settingSpecifiers" })
public interface CloudIntegrationServiceInfoResponse extends ConfigurableServiceInfoResponse {

	/**
	 * Get the ID.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = """
			The identifier to use as the `serviceIdentifier` of a cloud integration.""",
			example = "s10k.c2c.i9n.locus")
	String getId();

	/**
	 * Get the name.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = "The name to show.", example = "Locus Energy")
	String getLocalizedName();

	/**
	 * Get the description.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = "A description to show, if there is one.")
	String getLocalizedDescription();

	/**
	 * Get the URLs.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The URLs of the cloud service, by their names, such as `baseUrl`, `authorizationUrl`,
			and `tokenUrl`.""",
			example = "{\"baseUrl\":\"https://api.locusenergy.com\",\"tokenUrl\":\"https://api.locusenergy.com/oauth/token\"}")
	Map<String, String> getWellKnownUrls();

}
