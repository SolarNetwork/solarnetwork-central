/* ==================================================================
 * DatumDeleteJobResponse.java - 27/12/2026 8:20:00 am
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

package net.solarnetwork.central.reg.web.domain.expire;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.user.datum.expire.domain.DatumDeleteJobState;

/**
 * A datum delete job.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "DatumDeleteJob", description = "A job that deletes datum.")
@JsonPropertyOrder({ "id", "jobId", "userId", "jobState", "jobStateKey", "configuration",
		"percentComplete", "submitDate", "startedDate", "completionDate", "jobDuration", "success",
		"message", "resultCount" })
public interface DatumDeleteJobResponse {

	/**
	 * Get the job ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The job ID.", format = "uuid", example = ExpireApiDocs.JOB_ID_EXAMPLE)
	String getId();

	/**
	 * Get the job ID, as text.
	 *
	 * @return the value
	 */
	@Schema(description = "The job ID again, always as text.", example = ExpireApiDocs.JOB_ID_EXAMPLE)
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
	@Schema(description = "The " + ExpireApiDocs.JOB_STATE_LINK + " of the job.", example = "Completed")
	DatumDeleteJobState getJobState();

	/**
	 * Get the job state key.
	 *
	 * @return the value
	 */
	@Schema(description = "The key of the `jobState`.", allowableValues = { "u", "q", "p", "e", "c" },
			example = "c")
	String getJobStateKey();

	/**
	 * Get the criteria.
	 *
	 * @return the value
	 */
	@Schema(description = "The criteria of the datum to delete.")
	DatumDeleteCriteriaResponse getConfiguration();

	/**
	 * Get the amount complete.
	 *
	 * @return the value
	 */
	@Schema(description = "How much of the job is done, from `0` to `1`.", example = "1.0")
	double getPercentComplete();

	/**
	 * Get the submit date.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The date the job was submitted, as the number of milliseconds since the epoch.""",
			example = "1798311241925")
	long getSubmitDate();

	/**
	 * Get the start date.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The date the job started, as the number of milliseconds since the epoch, or `0` if it has
			not.""", example = "1798311368072")
	long getStartedDate();

	/**
	 * Get the completion date.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The date the job completed, as the number of milliseconds since the epoch, or `0` if it has
			not.""", example = "1798311368097")
	long getCompletionDate();

	/**
	 * Get the duration.
	 *
	 * @return the value
	 */
	@Schema(description = """
			How long the job has run for, as an ISO 8601 duration. It is `PT0S` until the job starts.""",
			example = "PT0.025S")
	String getJobDuration();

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
			A message about the result, or the error if the job failed. Left out until the job
			completes.""", example = "Deleted 18 datum.")
	String getMessage();

	/**
	 * Get the number of datum deleted.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The number of datum deleted so far, not including aggregates.""", example = "18")
	long getResultCount();

}
