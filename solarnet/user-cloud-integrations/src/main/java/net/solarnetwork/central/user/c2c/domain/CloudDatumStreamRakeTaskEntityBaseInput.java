/* ==================================================================
 * CloudDatumStreamRakeTaskEntityInput.java - 22/09/2025 9:44:28 am
 *
 * Copyright 2025 SolarNetwork.net Dev Team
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

import static java.time.Instant.now;
import static net.solarnetwork.central.domain.UserLongCompositePK.UNASSIGNED_ENTITY_ID;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.time.Instant;
import java.time.Period;
import java.util.Map;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamRakeTaskEntity;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamRelated;
import net.solarnetwork.central.domain.BasicClaimableJobState;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.domain.validation.PositiveTemporalAmount;
import net.solarnetwork.central.domain.validation.StartStopClaimableJobState;

/**
 * DTO for cloud datum stream rake task entity without a datum stream ID.
 *
 * @author matt
 * @version 1.2
 */
@Schema(name = "CloudDatumStreamRakeTaskItemInput",
		description = "A task that compares saved data with a cloud service to save.")
@SuppressWarnings("MultipleNullnessAnnotations")
public class CloudDatumStreamRakeTaskEntityBaseInput implements CloudDatumStreamRelated {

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
			How far back in time to compare the data, as an [ISO 8601
			period](https://en.wikipedia.org/wiki/ISO_8601#Durations) of years, months, weeks, and
			days, like `P1D` for one day.""", type = "string", example = "P1D")
	@NotNull
	@PositiveTemporalAmount
	private @Nullable Period offset;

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
			(executing), or `c` (completed). In any other state the task is not changed.
			This has no effect on new tasks.""", example = "[\"q\"]")
	private @Nullable Set<BasicClaimableJobState> requiredStates;

	/**
	 * Constructor.
	 */
	public CloudDatumStreamRakeTaskEntityBaseInput() {
		super();
	}

	/**
	 * Create an entity instance from this input.
	 *
	 * @param id
	 *        the ID to assign to the entity
	 * @return the entity
	 */
	@SuppressWarnings("NullAway")
	public CloudDatumStreamRakeTaskEntity toEntity(UserLongCompositePK id) {
		CloudDatumStreamRakeTaskEntity conf = new CloudDatumStreamRakeTaskEntity(
				requireNonNullArgument(id, "id"), now(), UNASSIGNED_ENTITY_ID, state, executeAt, offset);
		conf.setMessage(message);
		conf.setServiceProps(serviceProperties);
		return conf;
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
	 * Get the offset at which the data should be queried.
	 *
	 * @return the offset
	 */
	public @Nullable Period getOffset() {
		return offset;
	}

	/**
	 * Set the offset at which the data should be queried.
	 *
	 * @param offset
	 *        the offset to set
	 */
	public void setOffset(@Nullable Period offset) {
		this.offset = offset;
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
