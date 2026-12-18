/* ==================================================================
 * NodeArchivedStatusInput.java - 18/12/2026 4:11:38 pm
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

package net.solarnetwork.central.reg.web.domain.node;

import java.util.List;
import org.jspecify.annotations.Nullable;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

/**
 * An archived status to set on nodes, from a form.
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("MultipleNullnessAnnotations")
@Schema(name = "NodeArchivedStatusInput", description = "An archived status to set on nodes.")
public class NodeArchivedStatusInput {

	@Schema(description = """
			The IDs of the nodes to change, as a comma-delimited list or a repeated field.""",
			example = "[123, 234]")
	@NotEmpty
	private @Nullable List<@NotNull Long> nodeIds;

	@Schema(description = "`true` to archive the nodes, `false` to stop archiving them.")
	@NotNull
	private @Nullable Boolean archived;

	/**
	 * Constructor.
	 */
	public NodeArchivedStatusInput() {
		super();
	}

	/**
	 * Get the node IDs.
	 *
	 * @return the node IDs
	 */
	public final @Nullable List<Long> getNodeIds() {
		return nodeIds;
	}

	/**
	 * Set the node IDs.
	 *
	 * @param nodeIds
	 *        the node IDs to set
	 */
	public final void setNodeIds(@Nullable List<Long> nodeIds) {
		this.nodeIds = nodeIds;
	}

	/**
	 * Get the archived status.
	 *
	 * @return the archived status
	 */
	public final @Nullable Boolean getArchived() {
		return archived;
	}

	/**
	 * Set the archived status.
	 *
	 * @param archived
	 *        the archived status to set
	 */
	public final void setArchived(@Nullable Boolean archived) {
		this.archived = archived;
	}

}
