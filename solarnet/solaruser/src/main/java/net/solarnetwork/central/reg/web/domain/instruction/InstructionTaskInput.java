/* ==================================================================
 * InstructionTaskInput.java - 25/12/2026 11:28:11 am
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

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * An instruction task to save.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "InstructionTaskInput", description = "An instruction task to save or simulate.")
@JsonPropertyOrder({ "name", "enabled", "nodeId", "topic", "schedule", "state", "executeAt",
		"serviceProperties" })
public interface InstructionTaskInput {

	/**
	 * Get the name.
	 *
	 * @return the value
	 */
	@Schema(description = InstructionTaskApiDocs.NAME, requiredMode = Schema.RequiredMode.REQUIRED,
			maxLength = 64, example = "Morning lights")
	String getName();

	/**
	 * Get the enabled flag.
	 *
	 * @return the value
	 */
	@Schema(description = InstructionTaskApiDocs.ENABLED, defaultValue = "false", example = "true")
	boolean getEnabled();

	/**
	 * Get the node ID.
	 *
	 * @return the value
	 */
	@Schema(description = InstructionTaskApiDocs.NODE_ID, requiredMode = Schema.RequiredMode.REQUIRED,
			example = "123")
	Long getNodeId();

	/**
	 * Get the topic.
	 *
	 * @return the value
	 */
	@Schema(description = InstructionTaskApiDocs.TOPIC, requiredMode = Schema.RequiredMode.REQUIRED,
			maxLength = 64, example = "SetControlParameter")
	String getTopic();

	/**
	 * Get the schedule.
	 *
	 * @return the value
	 */
	@Schema(description = InstructionTaskApiDocs.SCHEDULE, requiredMode = Schema.RequiredMode.REQUIRED,
			maxLength = 64, example = "0 0 8 * * *")
	String getSchedule();

	/**
	 * Get the state.
	 *
	 * @return the value
	 */
	@Schema(description = InstructionTaskApiDocs.NEW_STATE, requiredMode = Schema.RequiredMode.REQUIRED,
			allowableValues = { "Queued", "Completed", "q", "c" }, example = "Queued")
	String getState();

	/**
	 * Get the date to execute the task next.
	 *
	 * @return the value
	 */
	@Schema(description = InstructionTaskApiDocs.EXECUTE_AT, requiredMode = Schema.RequiredMode.REQUIRED,
			example = "2026-12-26 08:00:00Z")
	String getExecuteAt();

	/**
	 * Get the service properties.
	 *
	 * @return the value
	 */
	@Schema(description = InstructionTaskApiDocs.SERVICE_PROPERTIES)
	InstructionTaskServiceProperties getServiceProperties();

}
