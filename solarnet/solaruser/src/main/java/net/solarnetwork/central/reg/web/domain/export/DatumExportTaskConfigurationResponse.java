/* ==================================================================
 * DatumExportTaskConfigurationResponse.java - 27/12/2026 10:00:00 pm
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
 * The configuration of an ad hoc export task.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "DatumExportTaskConfiguration",
		description = "The configuration of an ad hoc export task.")
@JsonPropertyOrder({ "name", "schedule", "dataConfiguration", "outputConfiguration",
		"destinationConfiguration" })
public interface DatumExportTaskConfigurationResponse {

	/**
	 * Get the name.
	 *
	 * @return the value
	 */
	@Schema(description = "The name of the export.", example = "Meters, January 2026")
	String getName();

	/**
	 * Get the schedule.
	 *
	 * @return the value
	 */
	@Schema(description = "The schedule, which is always `Adhoc`.", allowableValues = { "Adhoc" },
			example = "Adhoc")
	String getSchedule();

	/**
	 * Get the data configuration.
	 *
	 * @return the value
	 */
	@Schema(description = "The datum to export.")
	DatumExportTaskDataResponse getDataConfiguration();

	/**
	 * Get the output configuration.
	 *
	 * @return the value
	 */
	@Schema(description = "The format to export the datum in. Left out if none was given.")
	DatumExportTaskOutputResponse getOutputConfiguration();

	/**
	 * Get the destination configuration.
	 *
	 * @return the value
	 */
	@Schema(description = "The place to export the datum to. Left out if none was given.")
	DatumExportTaskDestinationResponse getDestinationConfiguration();

}
