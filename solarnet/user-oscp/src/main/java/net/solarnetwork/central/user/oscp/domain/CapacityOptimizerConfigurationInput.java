/* ==================================================================
 * CapacityOptimizerConfigurationInput.java - 15/08/2022 1:17:17 pm
 *
 * Copyright 2022 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.user.oscp.domain;

import static net.solarnetwork.central.domain.UserLongCompositePK.UNASSIGNED_ENTITY_ID;
import java.time.Instant;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.oscp.domain.CapacityOptimizerConfiguration;

/**
 * DTO for capacity optimizer configuration.
 *
 * @author matt
 * @version 1.1
 */
@Schema(name = "OscpCapacityOptimizerInput", description = """
		A capacity optimizer to save. The `serviceProps` can have:

		- `oauth-token-url`, `oauth-client-id`, and `oauth-client-secret`, to authenticate with OAuth
		  client credentials. The token URL must be an `http` or `https` URL. The secret needs the other
		  two, and is never given back. An update without it keeps the saved one, as long as the
		  `baseUrl` and `oauth-token-url` are not changed.
		- `http-headers`: an object of extra HTTP headers to send to the system.
		- `url-paths`: an object of paths to use in place of those of OSCP, by the name of the message.
		  They are added to the `baseUrl`, and must not lead to another server.
		- `group-asset-measurement`: `true` to send the measurements of each asset, in place of those of
		  the group as a whole.
		- `group-combined-asset-id`: an asset identifier, to send the measurements of all assets of a
		  group combined as those of one asset.""")
public class CapacityOptimizerConfigurationInput
		extends BaseOscpExternalSystemConfigurationInput<CapacityOptimizerConfiguration> {

	@SuppressWarnings("NullAway")
	@Override
	public CapacityOptimizerConfiguration toEntity(UserLongCompositePK id) {
		CapacityOptimizerConfiguration conf = new CapacityOptimizerConfiguration(id, Instant.now(),
				getName(), UNASSIGNED_ENTITY_ID, registrationStatus());
		populateConfiguration(conf);
		return conf;
	}

}
