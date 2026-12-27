/* ==================================================================
 * DatumExportFullConfigurations.java - 29/03/2018 5:29:21 PM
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
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.datum.export.domain.DataConfiguration;
import net.solarnetwork.central.datum.export.domain.DestinationConfiguration;
import net.solarnetwork.central.datum.export.domain.OutputConfiguration;

/**
 * DTO to consolidate datum export configuration details into a single response.
 *
 * @author matt
 * @version 2.1
 * @since 1.26
 */
@Schema(name = "DatumExportConfigurations",
		description = "The datum export configurations of an account.")
@JsonPropertyOrder({ "datumExportConfigs", "dataConfigs", "destinationConfigs", "outputConfigs" })
public class DatumExportFullConfigurations {

	@Schema(description = "The scheduled exports, in order of their names.")
	private final List<DatumExportProperties> datumExportConfigs;

	@Schema(description = "The data configurations, in order of their names.")
	private final List<? extends DataConfiguration> dataConfigs;

	@Schema(description = "The destination configurations, in order of their names.")
	private final List<? extends DestinationConfiguration> destinationConfigs;

	@Schema(description = "The output configurations, in order of their names.")
	private final List<? extends OutputConfiguration> outputConfigs;

	public DatumExportFullConfigurations(List<DatumExportProperties> datumExportConfigs,
			List<? extends DataConfiguration> dataConfigs,
			List<? extends DestinationConfiguration> destinationConfigs,
			List<? extends OutputConfiguration> outputConfigs) {
		super();
		this.datumExportConfigs = datumExportConfigs;
		this.dataConfigs = dataConfigs;
		this.destinationConfigs = destinationConfigs;
		this.outputConfigs = outputConfigs;
	}

	public List<DatumExportProperties> getDatumExportConfigs() {
		return datumExportConfigs;
	}

	public List<? extends DataConfiguration> getDataConfigs() {
		return dataConfigs;
	}

	public List<? extends DestinationConfiguration> getDestinationConfigs() {
		return destinationConfigs;
	}

	public List<? extends OutputConfiguration> getOutputConfigs() {
		return outputConfigs;
	}

}
