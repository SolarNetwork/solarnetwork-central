/* ==================================================================
 * DatumExportTaskResponse.java - 27/12/2026 10:00:00 pm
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
 * An ad hoc export task.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "DatumExportTask", description = "An ad hoc export of datum, which runs once.")
@JsonPropertyOrder({ "id", "userId", "scheduleTypeKey", "created", "config", "tokenId", "task" })
public interface DatumExportTaskResponse {

	/**
	 * Get the task ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The task ID.", format = "uuid", example = ExportApiDocs.TASK_ID_EXAMPLE)
	String getId();

	/**
	 * Get the user ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the account that owns the task.", example = "42")
	Long getUserId();

	/**
	 * Get the schedule type key.
	 *
	 * @return the value
	 */
	@Schema(description = "The key of the schedule, which is always `a` for ad hoc.",
			allowableValues = { "a" }, example = "a")
	String getScheduleTypeKey();

	/**
	 * Get the creation date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the task was submitted, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-27 21:36:33.750221Z")
	String getCreated();

	/**
	 * Get the configuration.
	 *
	 * @return the value
	 */
	@Schema(description = "The configuration of the export.")
	DatumExportTaskConfigurationResponse getConfig();

	/**
	 * Get the token ID.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The ID of the security token the task was submitted with. Left out if it was submitted
			in the SolarUser web application.""", example = ExportApiDocs.TOKEN_ID_EXAMPLE)
	String getTokenId();

	/**
	 * Get the execution.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The progress and result of the task. Left out of the response that submits it.""")
	DatumExportTaskExecutionResponse getTask();

}
