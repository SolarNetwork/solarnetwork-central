/* ==================================================================
 * DatumExportAdhocReferenceInput.java - 27/12/2026 10:00:00 pm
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

package net.solarnetwork.central.reg.web.domain.export;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * An ad hoc export to submit, that uses saved configurations.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "DatumExportAdhocReferenceInput", description = """
		An ad hoc export to submit, that uses a saved output configuration and destination
		configuration.""")
@JsonPropertyOrder({ "name", "dataConfiguration", "outputConfigurationId",
		"destinationConfigurationId" })
public interface DatumExportAdhocReferenceInput {

	/**
	 * Get the name.
	 *
	 * @return the value
	 */
	@Schema(description = """
			A name for the export, which can be used in the destination, for example in a file
			name.""", requiredMode = Schema.RequiredMode.REQUIRED, example = "Meters, January 2026")
	String getName();

	/**
	 * Get the data configuration.
	 *
	 * @return the value
	 */
	@Schema(description = "The datum to export.", requiredMode = Schema.RequiredMode.REQUIRED)
	DatumExportAdhocDataInput getDataConfiguration();

	/**
	 * Get the output configuration ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the output configuration to use.",
			requiredMode = Schema.RequiredMode.REQUIRED, example = ExportApiDocs.OUTPUT_ID_EXAMPLE)
	Long getOutputConfigurationId();

	/**
	 * Get the destination configuration ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the destination configuration to use.",
			requiredMode = Schema.RequiredMode.REQUIRED, example = ExportApiDocs.DESTINATION_ID_EXAMPLE)
	Long getDestinationConfigurationId();

}
