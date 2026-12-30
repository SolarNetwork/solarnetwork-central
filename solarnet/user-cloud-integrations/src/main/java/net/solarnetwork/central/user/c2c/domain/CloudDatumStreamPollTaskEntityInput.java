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

import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamPollTaskEntity;
import net.solarnetwork.central.domain.BasicClaimableJobState;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.domain.validation.StartStopClaimableJobState;

/**
 * DTO for cloud datum stream poll task entity.
 *
 * @author matt
 * @version 1.1
 */
@Schema(name = "CloudDatumStreamPollTaskInput",
		description = "A task that polls a cloud service for data to save.")
@SuppressWarnings("MultipleNullnessAnnotations")
public class CloudDatumStreamPollTaskEntityInput {

	@Schema(description = """
			The state to set: `q` (queued) to start the task, or `c` (completed) to stop it.
			The names `Queued` and `Completed` work as well.""", allowableValues = { "q", "c" },
			example = "q")
	@NotNull
	@StartStopClaimableJobState
	private @Nullable BasicClaimableJobState state;

	@Schema(description = """
			The date the task will next run, once it is queued, as an ISO 8601 date, like
			`2026-12-31 05:00:00Z`, or a number of milliseconds since the epoch.""", type = "string",
			format = "", example = "2026-12-31 05:00:00Z")
	@NotNull
	private @Nullable Instant executeAt;

	@Schema(description = """
			The date to collect data from, in the same forms as `executeAt`. After each execution it
			moves to the date that data was collected up to.""", type = "string", format = "",
			example = "2026-12-31 04:50:00Z")
	@NotNull
	private @Nullable Instant startAt;

	@Schema(description = "A message to save with the task, such as why it was stopped.",
			example = "Stopped for maintenance.")
	@Size(max = 4096)
	private @Nullable String message;

	@Schema(description = """
			Extra details about the task to save with it. The next execution of the task can replace
			them.""", example = "{\"because\":\"of maintenance\"}")
	private @Nullable Map<String, Object> serviceProperties;

	@Schema(description = """
			Only change the task if it is in one of these states: `q` (queued), `p` (claimed), `e`
			(executing), or `c` (completed). In any other state the task is not changed.""",
			example = "[\"q\"]")
	private @Nullable Set<BasicClaimableJobState> requiredStates;

	/**
	 * Constructor.
	 */
	public CloudDatumStreamPollTaskEntityInput() {
		super();
	}

	@SuppressWarnings("NullAway")
	public CloudDatumStreamPollTaskEntity toEntity(UserLongCompositePK id) {
		CloudDatumStreamPollTaskEntity conf = new CloudDatumStreamPollTaskEntity(
				requireNonNullArgument(id, "id"), state, executeAt, startAt);
		populateConfiguration(conf);
		return conf;
	}

	@SuppressWarnings("NullAway")
	private void populateConfiguration(CloudDatumStreamPollTaskEntity conf) {
		conf.setState(state);
		conf.setExecuteAt(executeAt);
		conf.setStartAt(startAt);
		conf.setMessage(message);
		conf.setServiceProps(serviceProperties);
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
	 * Get the start time at which the data should be queried.
	 *
	 * @return the date
	 */
	public final @Nullable Instant getStartAt() {
		return startAt;
	}

	/**
	 * Set the start time at which the data should be queried.
	 *
	 * @param startAt
	 *        the date to set
	 */
	public final void setStartAt(@Nullable Instant startAt) {
		this.startAt = startAt;
	}

	/**
	 * Get the time at which the job should next execute.
	 *
	 * @return the date
	 */
	public final @Nullable Instant getExecuteAt() {
		return executeAt;
	}

	/**
	 * Set the time at which the job should next execute.
	 *
	 * @param executeAt
	 *        the date to set
	 */
	public final void setExecuteAt(@Nullable Instant executeAt) {
		this.executeAt = executeAt;
	}

	/**
	 * Get the status message.
	 *
	 * @return the message
	 */
	public final @Nullable String getMessage() {
		return message;
	}

	/**
	 * Set the status message.
	 *
	 * @param message
	 *        the message to set
	 */
	public final void setMessage(@Nullable String message) {
		this.message = message;
	}

	/**
	 * Get the service properties.
	 *
	 * @return the service properties
	 */
	public @Nullable Map<String, Object> getServiceProperties() {
		return serviceProperties;
	}

	/**
	 * Set the service properties to use.
	 *
	 * @param serviceProperties
	 *        the service properties to set
	 */
	public void setServiceProperties(@Nullable Map<String, Object> serviceProperties) {
		this.serviceProperties = serviceProperties;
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
