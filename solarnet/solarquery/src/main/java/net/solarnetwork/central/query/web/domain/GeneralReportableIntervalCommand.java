/* ==================================================================
 * GeneralReportableIntervalCommand.java - Aug 28, 2014 6:06:46 AM
 * 
 * Copyright 2007-2014 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.query.web.domain;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import net.solarnetwork.central.query.domain.NodeSourceMetadataSearchFilter;

/**
 * Command for general reportable interval queries.
 * 
 * @author matt
 * @version 3.4
 */
public class GeneralReportableIntervalCommand implements NodeSourceMetadataSearchFilter {

	private @Nullable Long locationId;
	private Long @Nullable [] nodeIds;
	private @Nullable String sourceId;
	private @Nullable Instant startDate;
	private @Nullable LocalDateTime localStartDate;
	private @Nullable LocalDateTime localEndDate;
	private @Nullable Instant endDate;
	private @Nullable String metadataFilter;
	private boolean withNodeIds;
	private @Nullable Boolean includeStreamAliases;

	@Override
	public String toString() {
		StringBuilder builder = new StringBuilder();
		builder.append("GeneralReportableIntervalCommand{");
		if ( locationId != null ) {
			builder.append("locationId=");
			builder.append(locationId);
			builder.append(", ");
		}
		if ( nodeIds != null ) {
			builder.append("nodeIds=");
			builder.append(Arrays.toString(nodeIds));
			builder.append(", ");
		}
		if ( sourceId != null ) {
			builder.append("sourceId=");
			builder.append(sourceId);
			builder.append(", ");
		}
		if ( startDate != null ) {
			builder.append("startDate=");
			builder.append(startDate);
			builder.append(", ");
		}
		if ( endDate != null ) {
			builder.append("endDate=");
			builder.append(endDate);
			builder.append(", ");
		}
		if ( metadataFilter != null ) {
			builder.append("metadataFilter=");
			builder.append(metadataFilter);
			builder.append(", ");
		}
		builder.append("withNodeIds=");
		builder.append(withNodeIds);
		builder.append("}");
		return builder.toString();
	}

	/**
	 * Set a single node ID.
	 * 
	 * <p>
	 * This is a convenience method for requests that use a single node ID at a
	 * time. The node ID is still stored on the {@code nodeIds} array, just as
	 * the first value. Calling this method replaces any existing
	 * {@code nodeIds} value with a new array containing just the ID passed into
	 * this method.
	 * </p>
	 * 
	 * @param nodeId
	 *        the ID of the node
	 */
	@SuppressWarnings("InvalidParam")
	public void setNodeId(@Nullable Long nodeId) {
		this.nodeIds = new Long[] { nodeId };
	}

	/**
	 * Get the first node ID.
	 * 
	 * <p>
	 * This returns the first available node ID from the {@code nodeIds} array,
	 * or {@code null} if not available.
	 * </p>
	 * 
	 * @return the first node ID
	 */
	@Override
	public @Nullable Long getNodeId() {
		return this.nodeIds == null || this.nodeIds.length < 1 ? null : this.nodeIds[0];
	}

	/**
	 * Get the node IDs.
	 * 
	 * @return The node IDs.
	 * @since 1.2
	 */
	@Override
	public Long @Nullable [] getNodeIds() {
		return nodeIds;
	}

	/**
	 * Set the node IDs.
	 * 
	 * @param nodeIds
	 *        The node IDs to set.
	 * @since 1.2
	 */
	public void setNodeIds(Long @Nullable [] nodeIds) {
		this.nodeIds = nodeIds;
	}

	@Override
	public @Nullable String getSourceId() {
		return sourceId;
	}

	public void setSourceId(@Nullable String sourceId) {
		this.sourceId = sourceId;
	}

	/**
	 * Get the start date.
	 * 
	 * @return the start date
	 * @since 1.3
	 */
	@Override
	public @Nullable Instant getStartDate() {
		return startDate;
	}

	/**
	 * Set the start date.
	 * 
	 * @param startDate
	 *        the start date to set
	 * @since 1.3
	 */
	public void setStartDate(@Nullable Instant startDate) {
		this.startDate = startDate;
	}

	/**
	 * Get the end date.
	 * 
	 * @return the end date
	 * @since 1.3
	 */
	@Override
	public @Nullable Instant getEndDate() {
		return endDate;
	}

	/**
	 * Set the end date.
	 * 
	 * @param endDate
	 *        the end date to set
	 * @since 1.3
	 */
	public void setEndDate(@Nullable Instant endDate) {
		this.endDate = endDate;
	}

	/**
	 * Get the local start date.
	 * 
	 * @return the local start date
	 * @since 3.2
	 */
	public @Nullable LocalDateTime getLocalStartDate() {
		return localStartDate;
	}

	/**
	 * Set the local start date.
	 * 
	 * @param localStartDate
	 *        the date to set
	 * @since 3.2
	 */
	public void setLocalStartDate(@Nullable LocalDateTime localStartDate) {
		this.localStartDate = localStartDate;
	}

	/**
	 * Get the local end date.
	 * 
	 * @return the local end date
	 * @since 3.2
	 */
	public @Nullable LocalDateTime getLocalEndDate() {
		return localEndDate;
	}

	/**
	 * Set the local end date.
	 * 
	 * @param localEndDate
	 *        the date to set
	 * @since 3.2
	 */
	public void setLocalEndDate(@Nullable LocalDateTime localEndDate) {
		this.localEndDate = localEndDate;
	}

	public @Nullable Long getLocationId() {
		return locationId;
	}

	public void setLocationId(@Nullable Long locationId) {
		this.locationId = locationId;
	}

	/**
	 * Get the LDAP style metadata filter.
	 * 
	 * @return The configured filter.
	 * @since 1.2
	 */
	@Override
	public @Nullable String getMetadataFilter() {
		return metadataFilter;
	}

	/**
	 * Set the LDAP style metadata filter.
	 * 
	 * @param metadataFilter
	 *        The filter to set.
	 * @since 1.2
	 */
	public void setMetadataFilter(@Nullable String metadataFilter) {
		this.metadataFilter = metadataFilter;
	}

	/**
	 * Get the "with node IDs" flag.
	 * 
	 * @return {@literal true} to always include node IDs in the response
	 * @since 1.4
	 */
	public boolean isWithNodeIds() {
		return withNodeIds;
	}

	/**
	 * Set the "with node IDs" flag.
	 * 
	 * <p>
	 * When {@literal true} then node IDs are desired in the response.
	 * </p>
	 * 
	 * @param withNodeIds
	 *        {@literal true} to always include node IDs in the response
	 * @since 1.4
	 */
	public void setWithNodeIds(boolean withNodeIds) {
		this.withNodeIds = withNodeIds;
	}

	@Override
	public Boolean getWithNodeIds() {
		return withNodeIds;
	}

	@Override
	public Map<String, ?> getFilter() {
		return Map.of();
	}

	@Override
	public final @Nullable Boolean getIncludeStreamAliases() {
		return includeStreamAliases;
	}

	/**
	 * Set the include stream aliases mode.
	 *
	 * @param includeStreamAliases
	 *        the mode to set
	 * @since 3.3
	 */
	public final void setIncludeStreamAliases(@Nullable Boolean includeStreamAliases) {
		this.includeStreamAliases = includeStreamAliases;
	}

}
