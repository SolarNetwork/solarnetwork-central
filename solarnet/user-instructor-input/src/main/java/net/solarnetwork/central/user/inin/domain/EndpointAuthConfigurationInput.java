/* ==================================================================
 * EndpointAuthAuthConfigurationInput.java - 25/02/2024 7:51:34 am
 *
 * Copyright 2024 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.user.inin.domain;

import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.time.Instant;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.domain.UserUuidLongCompositePK;
import net.solarnetwork.central.inin.domain.EndpointAuthConfiguration;

/**
 * DTO for instruction input endpoint authorization configuration.
 *
 * @author matt
 * @version 1.1
 */
@Schema(name = "InstructionInputEndpointAuthorizationInput", description = """
		The settings of an authorization of a credential to post messages to an endpoint.""")
public class EndpointAuthConfigurationInput extends
		BaseInstructionInputConfigurationInput<EndpointAuthConfiguration, UserUuidLongCompositePK> {

	/**
	 * Constructor.
	 */
	public EndpointAuthConfigurationInput() {
		super();
	}

	@Override
	public EndpointAuthConfiguration toEntity(UserUuidLongCompositePK id, Instant date) {
		EndpointAuthConfiguration conf = new EndpointAuthConfiguration(requireNonNullArgument(id, "id"),
				date);
		populateConfiguration(conf);
		return conf;
	}

}
