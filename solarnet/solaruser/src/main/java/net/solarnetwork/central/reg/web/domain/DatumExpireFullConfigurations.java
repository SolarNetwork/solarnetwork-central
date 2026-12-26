/* ==================================================================
 * DatumExpireFullConfigurations.java - 10/07/2018 2:45:32 PM
 * 
 * Copyright 2018 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.reg.web.domain;

import java.util.List;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.user.datum.expire.domain.DataConfiguration;

/**
 * DTO to consolidate datum expire configuration details into a single response.
 * 
 * @author matt
 * @version 1.1
 */
@Schema(name = "DatumExpirePolicies", description = "The datum expire policies of an account.")
public class DatumExpireFullConfigurations {

	@Schema(description = "The policies, in order of their names.")
	private final List<? extends DataConfiguration> dataConfigs;

	public DatumExpireFullConfigurations(List<? extends DataConfiguration> dataConfigs) {
		super();
		this.dataConfigs = dataConfigs;
	}

	public List<? extends DataConfiguration> getDataConfigs() {
		return dataConfigs;
	}

}
