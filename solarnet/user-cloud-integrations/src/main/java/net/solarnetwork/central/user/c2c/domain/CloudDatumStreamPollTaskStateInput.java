/* ==================================================================
 * CloudDatumStreamPollTaskEntityInput.java - 12/10/2024 7:04:16 am
 *
 * Copyright 2024 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.user.c2c.domain;

import java.util.Set;
import org.jspecify.annotations.Nullable;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import net.solarnetwork.central.domain.BasicClaimableJobState;
import net.solarnetwork.central.domain.validation.StartStopClaimableJobState;

/**
 * DTO for cloud datum stream poll task state.
 *
 * @author matt
 * @version 1.1
 */
@Schema(name = "CloudDatumStreamPollTaskStateInput", description = "A state to set on a task.")
@SuppressWarnings("MultipleNullnessAnnotations")
public class CloudDatumStreamPollTaskStateInput {

	@Schema(description = """
			The state to set: `q` (queued) to start the task, or `c` (completed) to stop it.
			The names `Queued` and `Completed` work as well.""", allowableValues = { "q", "c" },
			example = "q")
	@NotNull
	@StartStopClaimableJobState
	private @Nullable BasicClaimableJobState state;

	@Schema(description = """
			Only change the task if it is in one of these states: `q` (queued), `p` (claimed), `e`
			(executing), or `c` (completed). In any other state the task is not changed.""",
			example = "[\"q\"]")
	private @Nullable Set<BasicClaimableJobState> requiredStates;

	/**
	 * Constructor.
	 */
	public CloudDatumStreamPollTaskStateInput() {
		super();
	}

	/**
	 * Get the job state.
	 *
	 * @return the state
	 */
	public final @Nullable BasicClaimableJobState getState() {
		return state;
	}

	/**
	 * Set the job state.
	 *
	 * @param state
	 *        the state to set
	 */
	public final void setState(@Nullable BasicClaimableJobState state) {
		this.state = state;
	}

	/**
	 * Get a list of states the job must have in order to perform an update.
	 *
	 * @return the states, or {@code null}
	 */
	public final @Nullable Set<BasicClaimableJobState> getRequiredStates() {
		return requiredStates;
	}

	/**
	 * Set a list of states the job must have in order to perform an update.
	 *
	 * @param requiredStates
	 *        the states to set, or {@code null}
	 */
	public final void setRequiredStates(@Nullable Set<BasicClaimableJobState> requiredStates) {
		this.requiredStates = requiredStates;
	}

}
