/* ==================================================================
 * DatumExportTaskExecutionResponse.java - 27/12/2026 10:00:00 pm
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
 * The progress and result of an ad hoc export task.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "DatumExportTaskExecution",
		description = "The progress and result of an ad hoc export task.")
@JsonPropertyOrder({ "id", "created", "modified", "userId", "tokenId", "exportDate", "statusKey",
		"success", "message", "completionDate", "config" })
public interface DatumExportTaskExecutionResponse {

	/**
	 * Get the task ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the task.", format = "uuid",
			example = ExportApiDocs.TASK_ID_EXAMPLE)
	String getId();

	/**
	 * Get the creation date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the task was submitted, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-27 21:36:33.750221Z")
	String getCreated();

	/**
	 * Get the modification date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the task last changed, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-27 21:41:11.925843Z")
	String getModified();

	/**
	 * Get the user ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the account that owns the task.", example = "42")
	Long getUserId();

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
	 * Get the export date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date of the export, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-27 21:36:33.750221Z")
	String getExportDate();

	/**
	 * Get the status key.
	 *
	 * @return the value
	 */
	@Schema(description = "The key of the " + ExportApiDocs.TASK_STATE_LINK + " of the task.",
			allowableValues = { "u", "q", "p", "e", "c" }, example = "c")
	String getStatusKey();

	/**
	 * Get the success flag.
	 *
	 * @return the value
	 */
	@Schema(description = """
			`true` if the task completed without an error. It is `false` until the task completes.""",
			example = "true")
	boolean getSuccess();

	/**
	 * Get the message.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The error, if the task failed. Some errors have an empty message.""")
	String getMessage();

	/**
	 * Get the completion date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the task completed, " + UserApiDocs.TIMESTAMP_FORM
			+ ". Left out until it does.", example = "2026-12-27 21:41:11.923118Z")
	String getCompletionDate();

	/**
	 * Get the configuration.
	 *
	 * @return the value
	 */
	@Schema(description = "The configuration of the export again, as given in the task.")
	DatumExportTaskConfigurationResponse getConfig();

}
