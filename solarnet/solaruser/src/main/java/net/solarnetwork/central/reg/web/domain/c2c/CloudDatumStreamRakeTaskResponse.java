/* ==================================================================
 * CloudDatumStreamRakeTaskResponse.java - 31/12/2026 8:00:00 am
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

package net.solarnetwork.central.reg.web.domain.c2c;

import java.util.Map;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;

/**
 * A cloud datum stream rake task.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "CloudDatumStreamRakeTask", description = """
		A task that compares saved data with a cloud service, and saves the differences.""")
@JsonPropertyOrder({ "userId", "configId", "datumStreamId", "state", "executeAt", "offset", "message",
		"serviceProperties" })
public interface CloudDatumStreamRakeTaskResponse {

	/**
	 * Get the user ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the account that owns the task.", example = "123")
	Long getUserId();

	/**
	 * Get the config ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the task.", example = "1")
	Long getConfigId();

	/**
	 * Get the datum stream ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the cloud datum stream.", example = "1")
	Long getDatumStreamId();

	/**
	 * Get the state.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The state of the task: `q` (queued) while it waits for `executeAt`, `p` (claimed) and
			`e` (executing) while it runs, or `c` (completed) when it is stopped.""",
			allowableValues = { "q", "p", "e", "c" }, example = "q")
	String getState();

	/**
	 * Get the execution date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the task will next run, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-31 05:00:00Z")
	String getExecuteAt();

	/**
	 * Get the offset.
	 *
	 * @return the value
	 */
	@Schema(description = """
			How far back in time the data is compared, as an ISO 8601 period of years, months, and
			days.""", example = "P1D")
	String getOffset();

	/**
	 * Get the message.
	 *
	 * @return the value
	 */
	@Schema(description = """
			A message about the last execution, such as what went wrong, or the one saved with the
			task.""", example = "Authentication failed.")
	String getMessage();

	/**
	 * Get the service properties.
	 *
	 * @return the value
	 */
	@Schema(description = """
			Extra details about the last execution, or those saved with the task.""",
			example = "{\"siteId\":1111}")
	Map<String, Object> getServiceProperties();

}
