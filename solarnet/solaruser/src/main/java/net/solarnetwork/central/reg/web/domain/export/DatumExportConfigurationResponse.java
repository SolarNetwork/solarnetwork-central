/* ==================================================================
 * DatumExportConfigurationResponse.java - 27/12/2026 10:00:00 pm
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
import net.solarnetwork.central.reg.web.domain.UserApiDocs;

/**
 * A scheduled datum export.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "DatumExportConfiguration", description = "A scheduled export of datum.")
@JsonPropertyOrder({ "id", "created", "userId", "name", "schedule", "scheduleKey", "minimumExportDate",
		"dataConfigurationId", "outputConfigurationId", "destinationConfigurationId", "timeZoneId",
		"tokenId", "hourDelayOffset" })
public interface DatumExportConfigurationResponse {

	/**
	 * Get the export configuration ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The export configuration ID.", example = ExportApiDocs.EXPORT_ID_EXAMPLE)
	Long getId();

	/**
	 * Get the creation date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the configuration was created, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-27 02:30:00.692667Z")
	String getCreated();

	/**
	 * Get the user ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the account that owns the configuration.", example = "42")
	Long getUserId();

	/**
	 * Get the name.
	 *
	 * @return the value
	 */
	@Schema(description = "The name of the export.", example = "Meters, daily")
	String getName();

	/**
	 * Get the schedule.
	 *
	 * @return the value
	 */
	@Schema(description = "The name of the `scheduleKey`.",
			allowableValues = { "Hourly", "Daily", "Weekly", "Monthly" }, example = "Daily")
	String getSchedule();

	/**
	 * Get the schedule key.
	 *
	 * @return the value
	 */
	@Schema(description = ExportApiDocs.SCHEDULE_KEY, allowableValues = { "h", "d", "w", "m" },
			example = "d")
	String getScheduleKey();

	/**
	 * Get the minimum export date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the next export starts from, " + UserApiDocs.TIMESTAMP_FORM
			+ ". It moves forward after each successful export.", example = "2026-12-26 11:00:00Z")
	String getMinimumExportDate();

	/**
	 * Get the data configuration ID.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The ID of the data configuration. Left out if the export has none.""",
			example = ExportApiDocs.DATA_ID_EXAMPLE)
	Long getDataConfigurationId();

	/**
	 * Get the output configuration ID.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The ID of the output configuration. Left out if the export has none.""",
			example = ExportApiDocs.OUTPUT_ID_EXAMPLE)
	Long getOutputConfigurationId();

	/**
	 * Get the destination configuration ID.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The ID of the destination configuration. Left out if the export has none.""",
			example = ExportApiDocs.DESTINATION_ID_EXAMPLE)
	Long getDestinationConfigurationId();

	/**
	 * Get the time zone ID.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The time zone of the account, which chooses when an hour, day, week, or month starts.
			Left out if the account has none, and then it is UTC.""", example = "Pacific/Auckland")
	String getTimeZoneId();

	/**
	 * Get the token ID.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The ID of the security token the export was last saved with, whose security policy limits
			what is exported. Left out if it was last saved in the SolarUser web application, and then
			no token limits it.""", example = ExportApiDocs.TOKEN_ID_EXAMPLE)
	String getTokenId();

	/**
	 * Get the hour delay offset.
	 *
	 * @return the value
	 */
	@Schema(description = "Not used, and normally `0`.", example = "0")
	int getHourDelayOffset();

}
