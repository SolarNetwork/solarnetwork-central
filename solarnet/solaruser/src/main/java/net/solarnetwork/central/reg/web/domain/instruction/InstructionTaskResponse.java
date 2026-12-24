/* ==================================================================
 * InstructionTaskResponse.java - 25/12/2026 11:31:20 am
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

package net.solarnetwork.central.reg.web.domain.instruction;

import java.util.Map;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;

/**
 * An instruction task.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "InstructionTask",
		description = "A task that gives instructions to a node on a schedule.")
@JsonPropertyOrder({ "userId", "configId", "enabled", "name", "nodeId", "topic", "schedule", "state",
		"executeAt", "serviceProperties", "lastExecuteAt", "message", "resultProperties" })
public interface InstructionTaskResponse {

	/**
	 * Get the user ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the account that owns the task.", example = "42")
	Long getUserId();

	/**
	 * Get the task ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The task ID.", example = InstructionTaskApiDocs.TASK_ID_EXAMPLE)
	Long getConfigId();

	/**
	 * Get the enabled flag.
	 *
	 * @return the value
	 */
	@Schema(description = InstructionTaskApiDocs.ENABLED, example = "true")
	boolean getEnabled();

	/**
	 * Get the name.
	 *
	 * @return the value
	 */
	@Schema(description = "The name of the task.", example = "Morning lights")
	String getName();

	/**
	 * Get the node ID.
	 *
	 * @return the value
	 */
	@Schema(description = InstructionTaskApiDocs.NODE_ID, example = "123")
	Long getNodeId();

	/**
	 * Get the topic.
	 *
	 * @return the value
	 */
	@Schema(description = InstructionTaskApiDocs.TOPIC, example = "SetControlParameter")
	String getTopic();

	/**
	 * Get the schedule.
	 *
	 * @return the value
	 */
	@Schema(description = InstructionTaskApiDocs.SCHEDULE, example = "0 0 8 * * *")
	String getSchedule();

	/**
	 * Get the state.
	 *
	 * @return the value
	 */
	@Schema(description = "The key of the " + InstructionTaskApiDocs.STATE_LINK + """
			: `q` (queued) if the task is executed when it is due, `p` (claimed) or `e` (executing) while
			it is executed, and `c` (completed) if it is stopped.""",
			allowableValues = { "u", "q", "p", "e", "c" }, example = "q")
	String getState();

	/**
	 * Get the date to execute the task next.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the task is due to be executed next, " + UserApiDocs.TIMESTAMP_FORM
			+ ".", example = "2026-12-26 08:00:00Z")
	String getExecuteAt();

	/**
	 * Get the service properties.
	 *
	 * @return the value
	 */
	@Schema(description = InstructionTaskApiDocs.SERVICE_PROPERTIES + " Left out if there are none.")
	InstructionTaskServiceProperties getServiceProperties();

	/**
	 * Get the date the task was last executed.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the task was last executed, " + UserApiDocs.TIMESTAMP_FORM
			+ ". Left out if it has not been.", example = "2026-12-25 08:00:01.570582Z")
	String getLastExecuteAt();

	/**
	 * Get the message.
	 *
	 * @return the value
	 */
	@Schema(description = """
			An error message, if the task failed when it was last executed.""",
			example = "Error executing task.")
	String getMessage();

	/**
	 * Get the result properties.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The details of the error, if the task failed when it was last executed, for example a
			`message`, and a `source` for the part of the task that failed.""")
	Map<String, Object> getResultProperties();

}
