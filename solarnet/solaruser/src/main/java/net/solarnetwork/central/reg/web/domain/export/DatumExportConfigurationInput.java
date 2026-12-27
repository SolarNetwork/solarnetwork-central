/* ==================================================================
 * DatumExportConfigurationInput.java - 27/12/2026 10:00:00 pm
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
 * A scheduled datum export to save.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "DatumExportConfigurationInput", description = "A scheduled export of datum to save.")
@JsonPropertyOrder({ "id", "name", "scheduleKey", "minimumExportDate", "dataConfigurationId",
		"outputConfigurationId", "destinationConfigurationId" })
public interface DatumExportConfigurationInput {

	/**
	 * Get the ID.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The ID of the export configuration to update. Leave it out to create one. It is
			ignored if the path has an ID.""", example = ExportApiDocs.EXPORT_ID_EXAMPLE)
	Long getId();

	/**
	 * Get the name.
	 *
	 * @return the value
	 */
	@Schema(description = """
			A name for the export, which can be used in the destination, for example in a file
			name.""", maxLength = 64, requiredMode = Schema.RequiredMode.REQUIRED,
			example = "Meters, daily")
	String getName();

	/**
	 * Get the schedule key.
	 *
	 * @return the value
	 */
	@Schema(description = ExportApiDocs.SCHEDULE_KEY, allowableValues = { "h", "d", "w", "m" },
			requiredMode = Schema.RequiredMode.REQUIRED, example = "d")
	String getScheduleKey();

	/**
	 * Get the minimum export date.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The date to export from, in `yyyy-MM-dd HH:mm:ss'Z'` form in the UTC time zone, or as
			the number of milliseconds since the epoch. The first export is of the whole hour,
			day, week, or month with this date, and runs when that much time has passed since the
			date itself, so give the start of an hour, day, week, or month in the time zone of the
			account. If left out, a new export starts with the current hour, day, week, or month,
			and an updated one continues from the date it already has.""",
			example = "2026-12-26 11:00:00Z")
	String getMinimumExportDate();

	/**
	 * Get the data configuration ID.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The ID of the data configuration to use. Nothing is exported without one.""",
			example = ExportApiDocs.DATA_ID_EXAMPLE)
	Long getDataConfigurationId();

	/**
	 * Get the output configuration ID.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The ID of the output configuration to use. Nothing is exported without one.""",
			example = ExportApiDocs.OUTPUT_ID_EXAMPLE)
	Long getOutputConfigurationId();

	/**
	 * Get the destination configuration ID.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The ID of the destination configuration to use. Nothing is exported without one.""",
			example = ExportApiDocs.DESTINATION_ID_EXAMPLE)
	Long getDestinationConfigurationId();

}
