/* ==================================================================
 * BaseDnp3ServerDataPointFilterInput.java - 2/01/2027 11:30:00 am
 *
 * Copyright 2027 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.reg.web.domain.dnp3;

import java.util.List;
import org.jspecify.annotations.Nullable;
import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.dnp3.dao.BasicFilter;

/**
 * Base class for the search criteria of DNP3 server data points to update.
 *
 * @author matt
 * @version 1.0
 */
public abstract class BaseDnp3ServerDataPointFilterInput extends Dnp3ServerFilterInput {

	@Schema(description = "A single index to match.")
	@JsonSetter(nulls = Nulls.FAIL)
	private @Nullable Integer index;

	@Schema(description = "A list of indexes to match.")
	@JsonSetter(nulls = Nulls.FAIL, contentNulls = Nulls.FAIL)
	private @Nullable List<Integer> indexes;

	@Schema(description = "A single node ID to match.")
	@JsonSetter(nulls = Nulls.FAIL)
	private @Nullable Long nodeId;

	@Schema(description = "A list of node IDs to match.")
	@JsonSetter(nulls = Nulls.FAIL, contentNulls = Nulls.FAIL)
	private @Nullable List<Long> nodeIds;

	@Override
	protected void populateFilter(BasicFilter filter) {
		super.populateFilter(filter);
		filter.setIndexes(values("indexes", index, indexes).toArray(Integer[]::new));
		filter.setNodeIds(values("nodeIds", nodeId, nodeIds).toArray(Long[]::new));
	}

	/**
	 * Get the index.
	 *
	 * @return the value to match
	 */
	public final @Nullable Integer getIndex() {
		return index;
	}

	/**
	 * Set the index.
	 *
	 * @param index
	 *        the value to match
	 */
	public final void setIndex(@Nullable Integer index) {
		this.index = index;
	}

	/**
	 * Get the indexes.
	 *
	 * @return the value to match
	 */
	public final @Nullable List<Integer> getIndexes() {
		return indexes;
	}

	/**
	 * Set the indexes.
	 *
	 * @param indexes
	 *        the value to match
	 */
	public final void setIndexes(@Nullable List<Integer> indexes) {
		this.indexes = indexes;
	}

	/**
	 * Get the node ID.
	 *
	 * @return the value to match
	 */
	public final @Nullable Long getNodeId() {
		return nodeId;
	}

	/**
	 * Set the node ID.
	 *
	 * @param nodeId
	 *        the value to match
	 */
	public final void setNodeId(@Nullable Long nodeId) {
		this.nodeId = nodeId;
	}

	/**
	 * Get the node IDs.
	 *
	 * @return the value to match
	 */
	public final @Nullable List<Long> getNodeIds() {
		return nodeIds;
	}

	/**
	 * Set the node IDs.
	 *
	 * @param nodeIds
	 *        the value to match
	 */
	public final void setNodeIds(@Nullable List<Long> nodeIds) {
		this.nodeIds = nodeIds;
	}

}
