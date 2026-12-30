/* ==================================================================
 * EndpointConfiguration.java - 28/03/2024 11:33:36 am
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

package net.solarnetwork.central.inin.domain;

import static net.solarnetwork.util.ObjectUtils.nonnull;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.io.Serial;
import java.time.Instant;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import net.solarnetwork.central.dao.BaseUserModifiableEntity;
import net.solarnetwork.central.domain.UserUuidPK;

/**
 * Datum input endpoint configuration.
 *
 * @author matt
 * @version 1.3
 */
@JsonIgnoreProperties({ "id" })
@JsonPropertyOrder({ "userId", "endpointId", "created", "modified", "enabled", "name", "nodeIds",
		"requestTransformId", "responseTransformId", "maxExecutionSeconds", "userMetadataPath",
		"requestContentType", "responseContentType", "tokenId" })
public class EndpointConfiguration extends BaseUserModifiableEntity<EndpointConfiguration, UserUuidPK>
		implements InstructionInputConfigurationEntity<EndpointConfiguration, UserUuidPK> {

	@Serial
	private static final long serialVersionUID = 2868500125327336304L;

	/** The {@code maxExecutionSeconds} property default value. */
	public static final int DEFAULT_MAX_EXECUTION_SECONDS = 10;

	private String name;
	private @Nullable Set<Long> nodeIds;
	private @Nullable Long requestTransformId;
	private @Nullable Long responseTransformId;
	private int maxExecutionSeconds = DEFAULT_MAX_EXECUTION_SECONDS;
	private @Nullable String userMetadataPath;
	private @Nullable String requestContentType;
	private @Nullable String responseContentType;
	private @Nullable String tokenId;

	/**
	 * Constructor.
	 *
	 * @param id
	 *        the ID
	 * @param created
	 *        the creation date
	 * @param name
	 *        the configuration name
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public EndpointConfiguration(UserUuidPK id, Instant created, String name) {
		super(id, created);
		this.name = requireNonNullArgument(name, "name");
	}

	/**
	 * Constructor.
	 *
	 * @param userId
	 *        the user ID
	 * @param entityId
	 *        the entity ID
	 * @param created
	 *        the creation date
	 * @param name
	 *        the configuration name
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public EndpointConfiguration(Long userId, UUID entityId, Instant created, String name) {
		this(new UserUuidPK(userId, entityId), created, name);
	}

	@Override
	public EndpointConfiguration copyWithId(UserUuidPK id) {
		var copy = new EndpointConfiguration(id, created(), name);
		copyTo(copy);
		return copy;
	}

	@Override
	public void copyTo(EndpointConfiguration entity) {
		super.copyTo(entity);
		entity.setName(name);
		entity.setNodeIds(nodeIds);
		entity.setRequestTransformId(requestTransformId);
		entity.setResponseTransformId(responseTransformId);
		entity.setMaxExecutionSeconds(maxExecutionSeconds);
		entity.setUserMetadataPath(userMetadataPath);
		entity.setRequestContentType(requestContentType);
		entity.setResponseContentType(responseContentType);
		entity.setTokenId(tokenId);
	}

	@Override
	public boolean isSameAs(@Nullable EndpointConfiguration other) {
		if ( !super.isSameAs(other) ) {
			return false;
		}
		final var o = nonnull(other, "other");
		// @formatter:off
		return Objects.equals(this.name, o.name)
				&& Objects.equals(this.nodeIds, o.nodeIds)
				&& Objects.equals(this.requestTransformId, o.requestTransformId)
				&& Objects.equals(this.responseTransformId, o.responseTransformId)
				&& this.maxExecutionSeconds == o.maxExecutionSeconds
				&& Objects.equals(this.userMetadataPath, o.userMetadataPath)
				&& Objects.equals(requestContentType, o.requestContentType)
				&& Objects.equals(responseContentType, o.responseContentType)
				&& Objects.equals(this.tokenId, o.tokenId)
				;
		// @formatter:on
	}

	@Override
	public String toString() {
		StringBuilder builder = new StringBuilder();
		builder.append("Endpoint{");
		if ( getUserId() != null ) {
			builder.append("userId=");
			builder.append(getUserId());
			builder.append(", ");
		}
		if ( getEndpointId() != null ) {
			builder.append("endpointId=");
			builder.append(getEndpointId());
			builder.append(", ");
		}
		if ( name != null ) {
			builder.append("name=");
			builder.append(name);
			builder.append(", ");
		}
		if ( nodeIds != null ) {
			builder.append("nodeIds=");
			builder.append(nodeIds);
			builder.append(", ");
		}
		if ( requestTransformId != null ) {
			builder.append("requestTransformId=");
			builder.append(requestTransformId);
			builder.append(", ");
		}
		if ( responseTransformId != null ) {
			builder.append("responseTransformId=");
			builder.append(responseTransformId);
			builder.append(", ");
		}
		builder.append("maxExecutionSeconds=");
		builder.append(maxExecutionSeconds);
		if ( userMetadataPath != null ) {
			builder.append(", userMetadataPath=");
			builder.append(userMetadataPath);
		}
		builder.append(", enabled=");
		builder.append(isEnabled());
		builder.append("}");
		return builder.toString();
	}

	/**
	 * Get the endpoint ID.
	 *
	 * @return the endpoint ID
	 */
	public final UUID getEndpointId() {
		return id().getUuid();
	}

	/**
	 * Get the name.
	 *
	 * @return the name
	 */
	public final String getName() {
		return name;
	}

	/**
	 * Set the name.
	 *
	 * @param name
	 *        the name to set
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public final void setName(String name) {
		this.name = requireNonNullArgument(name, "name");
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
	public final @Nullable Set<Long> getNodeIds() {
		return nodeIds;
	}

	/**
	 * Set the IDs of the nodes to give each instruction to, instead of the node
	 * the associated request transform provides.
	 *
	 * @param nodeIds
	 *        the node IDs to set
	 */
	public final void setNodeIds(@Nullable Set<Long> nodeIds) {
		this.nodeIds = nodeIds;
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
	 * @param transformId
	 *        the ID to set
	 */
	public final void setRequestTransformId(@Nullable Long transformId) {
		this.requestTransformId = transformId;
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
	 * @param transformId
	 *        the ID to set
	 */
	public final void setResponseTransformId(@Nullable Long transformId) {
		this.responseTransformId = transformId;
	}

	/**
	 * Get the maximum execution seconds.
	 *
	 * @return the seconds; defaults to {@link #DEFAULT_MAX_EXECUTION_SECONDS}
	 */
	public final int getMaxExecutionSeconds() {
		return maxExecutionSeconds;
	}

	/**
	 * Set the maximum execution seconds.
	 *
	 * @param maxExecutionSeconds
	 *        the seconds to set; anything less than 1 will be saved as 1
	 */
	public final void setMaxExecutionSeconds(int maxExecutionSeconds) {
		this.maxExecutionSeconds = (maxExecutionSeconds > 0 ? maxExecutionSeconds : 1);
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

	/**
	 * Get the ID of the security token that last saved this configuration.
	 *
	 * @return the token ID, or {@code null} if a token was not used
	 * @since 1.3
	 */
	public final @Nullable String getTokenId() {
		return tokenId;
	}

	/**
	 * Set the ID of the security token that last saved this configuration.
	 *
	 * @param tokenId
	 *        the token ID to set, or {@code null} if a token was not used
	 * @since 1.3
	 */
	public final void setTokenId(@Nullable String tokenId) {
		this.tokenId = tokenId;
	}

}
