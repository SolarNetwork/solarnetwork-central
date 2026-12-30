/* ==================================================================
 * EndpointConfigurationInput.java - 25/02/2024 7:47:43 am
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

package net.solarnetwork.central.user.inin.domain;

import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import net.solarnetwork.central.domain.UserUuidPK;
import net.solarnetwork.central.domain.validation.ValidContentType;
import net.solarnetwork.central.inin.domain.EndpointConfiguration;
import net.solarnetwork.central.inin.domain.TransformConfiguration;
import net.solarnetwork.util.StringUtils;
import tools.jackson.databind.annotation.JsonDeserialize;

/**
 * DTO for instruction input endpoint configuration.
 *
 * @author matt
 * @version 1.4
 */
@SuppressWarnings("MultipleNullnessAnnotations")
@Schema(name = "InstructionInputEndpointInput",
		description = "A URL to post messages to, that are converted to instructions.")
public class EndpointConfigurationInput
		extends BaseInstructionInputConfigurationInput<EndpointConfiguration, UserUuidPK> {

	@Schema(description = "A name for the endpoint.", example = "Power limit")
	@NotNull
	@NotBlank
	@Size(max = 64)
	private @Nullable String name;

	@Schema(description = """
			The IDs of the nodes to give the instructions to. Each instruction that the request
			transform makes is given to all of them, whatever node ID the transform gives. If left out,
			the client can choose them with the `nodeIds` query parameter of the posted request, a
			comma-delimited list. Without that the transform must give the node ID of each instruction.
			The nodes must be the account's: this is not checked here, but posts for any other node
			are refused.""", example = "[123]")
	private @Nullable List<@NotNull Long> nodeIds;

	@Schema(description = """
			The ID of the request transform, that converts the posted message to instructions.""",
			example = "1")
	@NotNull
	private @Nullable Long requestTransformId;

	@Schema(description = """
			The ID of the response transform, that converts the results of the instructions to the
			response.""", example = "1")
	@NotNull
	private @Nullable Long responseTransformId;

	@Schema(description = """
			The number of seconds to wait for the results of the instructions, up to 60. The response
			is made without the results of any instruction that is not completed or declined by then:
			it can still be executed later. `1` is used for anything less.""", defaultValue = "10",
			example = "10")
	private int maxExecutionSeconds = EndpointConfiguration.DEFAULT_MAX_EXECUTION_SECONDS;

	@Schema(description = """
			The path of some metadata of the account to give to the transforms, as a `user-meta`
			parameter with JSON text.""", example = "/pm/tariffs/schedule-01")
	private @Nullable String userMetadataPath;

	@Schema(description = """
			The content type to treat the posted message as, whatever the `Content-Type` of the posted
			request is. If left out, or empty, that of the request is used.""",
			example = "application/json")
	@Size(max = 96)
	@ValidContentType
	private @Nullable String requestContentType;

	@Schema(description = """
			The `Content-Type` of the response to a posted request, whatever the `Accept` header of
			the request is. If left out, or empty, the value of the `Accept` header is used.""",
			example = "application/json")
	@Size(max = 96)
	@ValidContentType
	private @Nullable String responseContentType;

	/**
	 * Constructor.
	 */
	public EndpointConfigurationInput() {
		super();
	}

	@SuppressWarnings("NullAway")
	@Override
	public EndpointConfiguration toEntity(UserUuidPK id, Instant date) {
		EndpointConfiguration conf = new EndpointConfiguration(requireNonNullArgument(id, "id"), date,
				name);
		populateConfiguration(conf);
		return conf;
	}

	@SuppressWarnings("NullAway")
	@Override
	protected void populateConfiguration(EndpointConfiguration conf) {
		super.populateConfiguration(conf);
		conf.setName(name);
		conf.setNodeIds(getNodeIds());
		conf.setRequestTransformId(requestTransformId);
		conf.setResponseTransformId(responseTransformId);
		conf.setMaxExecutionSeconds(maxExecutionSeconds);
		conf.setUserMetadataPath(userMetadataPath);
		conf.setRequestContentType(requestContentType);
		conf.setResponseContentType(responseContentType);
	}

	/**
	 * Get the name.
	 *
	 * @return the name
	 */
	public @Nullable String getName() {
		return name;
	}

	/**
	 * Set the name.
	 *
	 * @param name
	 *        the name to set
	 */
	public void setName(@Nullable String name) {
		this.name = name;
	}

	/**
	 * Get the IDs of the nodes to give each instruction to, instead of the node
	 * the associated request transform provides.
	 *
	 * <p>
	 * If not set, then a {@code nodeIds} parameter of the posted request is
	 * used, if there is one.
	 * </p>
	 *
	 * @return the node IDs
	 */
	public @Nullable Set<Long> getNodeIds() {
		return (nodeIds != null ? new LinkedHashSet<>(nodeIds) : null);
	}

	/**
	 * Set the IDs of the nodes to give each instruction to, instead of the node
	 * the associated request transform provides.
	 *
	 * @param nodeIds
	 *        the node IDs to set
	 */
	@JsonDeserialize(as = LinkedHashSet.class) // keep the order
	public void setNodeIds(@Nullable Set<Long> nodeIds) {
		this.nodeIds = (nodeIds != null ? new ArrayList<>(nodeIds) : null);
	}

	/**
	 * Get the node IDs as a comma-delimited string.
	 *
	 * @return the delimited string
	 */
	@Schema(hidden = true)
	public @Nullable String getNodeIdsValue() {
		return StringUtils.commaDelimitedStringFromCollection(nodeIds);
	}

	/**
	 * Set the node IDs set as a comma-delimited string.
	 *
	 * @param value
	 *        the comma-delimited string of node IDs to set
	 */
	public void setNodeIdsValue(@Nullable String value) {
		Set<String> vals = StringUtils.commaDelimitedStringToSet(value);
		Set<Long> nums = null;
		if ( vals != null ) {
			nums = new LinkedHashSet<>(vals.size());
			for ( String val : vals ) {
				try {
					nums.add(Long.valueOf(val));
				} catch ( IllegalArgumentException e ) {
					// ignore and continue
				}
			}
			if ( nums.isEmpty() ) {
				nums = null;
			}
		}
		setNodeIds(nums);
	}

	/**
	 * Get the ID of the associated request {@link TransformConfiguration}
	 * entity.
	 *
	 * @return the ID
	 */
	public final @Nullable Long getRequestTransformId() {
		return requestTransformId;
	}

	/**
	 * Set the ID of the associated request {@link TransformConfiguration}
	 * entity.
	 *
	 * @param requestTransformId
	 *        the ID to set
	 */
	public final void setRequestTransformId(@Nullable Long requestTransformId) {
		this.requestTransformId = requestTransformId;
	}

	/**
	 * Get the ID of the associated response {@link TransformConfiguration}
	 * entity.
	 *
	 * @return the ID
	 */
	public final @Nullable Long getResponseTransformId() {
		return responseTransformId;
	}

	/**
	 * Set the ID of the associated response {@link TransformConfiguration}
	 * entity.
	 *
	 * @param responseTransformId
	 *        the ID to set
	 */
	public final void setResponseTransformId(@Nullable Long responseTransformId) {
		this.responseTransformId = responseTransformId;
	}

	/**
	 * Get the maximum execution seconds.
	 *
	 * @return the seconds; defaults to
	 *         {@link EndpointConfiguration#DEFAULT_MAX_EXECUTION_SECONDS}
	 */
	public final int getMaxExecutionSeconds() {
		return maxExecutionSeconds;
	}

	/**
	 * Set the maximum execution seconds.
	 *
	 * @param maxExecutionSeconds
	 *        the seconds to set; {@code null} will be saved as
	 *        {@link EndpointConfiguration#DEFAULT_MAX_EXECUTION_SECONDS} and
	 *        anything less than 1 will be saved as 1
	 */
	public final void setMaxExecutionSeconds(@Nullable Integer maxExecutionSeconds) {
		if ( maxExecutionSeconds == null ) {
			this.maxExecutionSeconds = EndpointConfiguration.DEFAULT_MAX_EXECUTION_SECONDS;
		} else {
			this.maxExecutionSeconds = (maxExecutionSeconds > 0 ? maxExecutionSeconds : 1);
		}
	}

	/**
	 * Get the user metadata path to provide to the transforms.
	 *
	 * @return the userMetadataPath the user metadata path to extract
	 * @since 1.1
	 */
	public final @Nullable String getUserMetadataPath() {
		return userMetadataPath;
	}

	/**
	 * Set the user metadata path to provide to the transforms.
	 *
	 * @param userMetadataPath
	 *        the user metadata path to set
	 * @see net.solarnetwork.domain.datum.DatumMetadataOperations#metadataAtPath(String)
	 * @since 1.1
	 */
	public final void setUserMetadataPath(@Nullable String userMetadataPath) {
		this.userMetadataPath = userMetadataPath;
	}

	/**
	 * Get an implicit request content type.
	 *
	 * @return the request content type to assume
	 * @since 1.2
	 */
	public final @Nullable String getRequestContentType() {
		return requestContentType;
	}

	/**
	 * Set an implicit request content type.
	 *
	 * @param requestContentType
	 *        the request content to assume, or {@code null} to; a blank value
	 *        will be normalized to {@code null}
	 * @since 1.2
	 */
	public final void setRequestContentType(@Nullable String requestContentType) {
		if ( requestContentType != null && requestContentType.isBlank() ) {
			requestContentType = null;
		}
		this.requestContentType = requestContentType;
	}

	/**
	 * Get an explicit response content type.
	 *
	 * @return the response content type to use, or {@code null} to use the one
	 *         requested by the {@code Accept} header of the request
	 * @since 1.2
	 */
	public final @Nullable String getResponseContentType() {
		return responseContentType;
	}

	/**
	 * Set an explicit response content type.
	 *
	 * @param responseContentType
	 *        the response content type to use, or {@code null} to use the one
	 *        requested by the {@code Accept} header of the request; a blank
	 *        value will be normalized to {@code null}
	 * @since 1.2
	 */
	public final void setResponseContentType(@Nullable String responseContentType) {
		if ( responseContentType != null && responseContentType.isBlank() ) {
			responseContentType = null;
		}
		this.responseContentType = responseContentType;
	}

}
