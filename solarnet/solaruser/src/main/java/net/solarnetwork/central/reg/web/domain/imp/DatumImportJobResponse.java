/* ==================================================================
 * DatumImportJobResponse.java - 29/12/2026 7:30:00 am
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

package net.solarnetwork.central.reg.web.domain.imp;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.datum.imp.domain.DatumImportState;

/**
 * A datum import job.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "DatumImportJob", description = "A job that imports datum.")
@JsonPropertyOrder({ "jobId", "userId", "jobState", "groupKey", "configuration", "percentComplete",
		"loadedCount", "submitDate", "importDate", "startedDate", "completionDate", "success", "message",
		"done", "cancelled" })
public interface DatumImportJobResponse {

	/**
	 * Get the job ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The job ID.", format = "uuid", example = ImportApiDocs.JOB_ID_EXAMPLE)
	String getJobId();

	/**
	 * Get the user ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the account that owns the job.", example = "42")
	Long getUserId();

	/**
	 * Get the job state.
	 *
	 * @return the value
	 */
	@Schema(description = "The " + ImportApiDocs.JOB_STATE_LINK + " of the job.", example = "Completed")
	DatumImportState getJobState();

	/**
	 * Get the group key.
	 *
	 * @return the value
	 */
	@Schema(description = ImportApiDocs.GROUP_KEY, example = ImportApiDocs.GROUP_KEY_EXAMPLE)
	String getGroupKey();

	/**
	 * Get the configuration.
	 *
	 * @return the value
	 */
	@Schema(description = "The configuration of the import.")
	DatumImportConfigurationResponse getConfiguration();

	/**
	 * Get the amount complete.
	 *
	 * @return the value
	 */
	@Schema(description = """
			How much of the data was read, from `0` to `1`. A job that failed can have `1` as well.""",
			example = "1.0")
	double getPercentComplete();

	/**
	 * Get the loaded count.
	 *
	 * @return the value
	 */
	@Schema(description = "How many datum were imported so far.", example = "5")
	long getLoadedCount();

	/**
	 * Get the submit date.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The date the job was submitted, as the number of milliseconds since the epoch.""",
			example = "1798479583457")
	long getSubmitDate();

	/**
	 * Get the import date.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The date that the imported datum are recorded as received, as the number of milliseconds
			since the epoch. It is about the same as `submitDate`.""", example = "1798479583456")
	long getImportDate();

	/**
	 * Get the start date.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The date the job started, as the number of milliseconds since the epoch, or `0` if it has
			not.""", example = "1798479603037")
	long getStartedDate();

	/**
	 * Get the completion date.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The date the job completed, as the number of milliseconds since the epoch, or `0` if it has
			not.""", example = "1798479603126")
	long getCompletionDate();

	/**
	 * Get the success flag.
	 *
	 * @return the value
	 */
	@Schema(description = """
			`true` if the job completed without an error. It is `false` until the job completes.""",
			example = "true")
	boolean getSuccess();

	/**
	 * Get the message.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The result, or the error if the job failed. If a line of the data caused the error, the
			message ends with the number of that line and its content, in a
			`<span class="input-line">` element. The content is left out if the line is not valid CSV.
			It is not escaped in any way, so do not show the message as HTML. Left out until the job
			completes.""", example = "Loaded 5 datum.")
	String getMessage();

	/**
	 * Get the done flag.
	 *
	 * @return the value
	 */
	@Schema(description = """
			`true` if the job has ended: it completed, with or without an error, or it was
			cancelled.""", example = "true")
	boolean getDone();

	/**
	 * Get the cancelled flag.
	 *
	 * @return the value
	 */
	@Schema(description = """
			`true` if the job was cancelled, by deleting it before it completed.""", example = "false")
	boolean getCancelled();

}
