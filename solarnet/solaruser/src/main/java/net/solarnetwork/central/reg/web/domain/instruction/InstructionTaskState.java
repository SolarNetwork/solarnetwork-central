/* ==================================================================
 * InstructionTaskState.java - 25/12/2026 11:30:02 am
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

import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.domain.BasicClaimableJobState;

/**
 * The names of the states of an instruction task.
 *
 * <p>
 * This is an API documentation type only: the names are those of
 * {@link BasicClaimableJobState}, which is written as its key in responses.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "InstructionTaskState", description = "The state of an instruction task.",
		enumAsRef = true)
public enum InstructionTaskState {

	/** Not known. */
	Unknown,

	/** Waiting to be executed. */
	Queued,

	/** About to be executed. */
	Claimed,

	/** Being executed. */
	Executing,

	/** Stopped. */
	Completed;

}
