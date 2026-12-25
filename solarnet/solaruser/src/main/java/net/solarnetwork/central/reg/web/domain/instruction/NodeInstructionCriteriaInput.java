/* ==================================================================
 * NodeInstructionCriteriaInput.java - 26/12/2026 8:05:00 am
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

import java.time.Instant;
import java.util.List;
import org.jspecify.annotations.Nullable;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import net.solarnetwork.central.instructor.domain.InstructionFilter;
import net.solarnetwork.central.instructor.support.SimpleInstructionFilter;
import net.solarnetwork.domain.InstructionStatus.InstructionState;

/**
 * Criteria of the instructions to update the state of, from a form.
 *
 * <p>
 * The new state is not part of the criteria, so there is no {@code state}
 * property here. The API documentation of the form is in
 * {@link NodeInstructionStateUpdateParameters}.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
public class NodeInstructionCriteriaInput {

	private @Nullable Long nodeId;

	@Size(min = 1)
	private Long @Nullable [] nodeIds;

	private @Nullable Long instructionId;

	@Size(min = 1)
	private Long @Nullable [] instructionIds;

	@Size(min = 1)
	private @Nullable List<@NotNull InstructionState> states;

	private @Nullable Instant startDate;

	private @Nullable Instant endDate;

	/**
	 * Constructor.
	 */
	public NodeInstructionCriteriaInput() {
		super();
	}

	/**
	 * Create a filter from this validated input.
	 *
	 * @return the new filter
	 */
	public final InstructionFilter toFilter() {
		final SimpleInstructionFilter result = new SimpleInstructionFilter();
		if ( nodeIds != null ) {
			result.setNodeIds(nodeIds);
		} else {
			result.setNodeId(nodeId);
		}
		if ( instructionIds != null ) {
			result.setInstructionIds(instructionIds);
		} else if ( instructionId != null ) {
			result.setInstructionIds(new Long[] { instructionId });
		}
		result.setStates(states);
		result.setStartDate(startDate);
		result.setEndDate(endDate);
		return result;
	}

	/**
	 * Test if at least one of the criteria is provided.
	 *
	 * <p>
	 * An update of every instruction of an account is not supported.
	 * </p>
	 *
	 * @return {@code true} if some criteria is provided
	 */
	@AssertTrue
	public final boolean isCriteriaProvided() {
		return (nodeId != null || nodeIds != null || instructionId != null || instructionIds != null
				|| states != null || startDate != null || endDate != null);
	}

	/**
	 * Get the node ID.
	 *
	 * @return the ID of the node to match
	 */
	public final @Nullable Long getNodeId() {
		return nodeId;
	}

	/**
	 * Set the node ID.
	 *
	 * @param nodeId
	 *        the node ID to set
	 */
	public final void setNodeId(@Nullable Long nodeId) {
		this.nodeId = nodeId;
	}

	/**
	 * Get the node IDs.
	 *
	 * @return the IDs of the nodes to match, which take precedence over
	 *         {@code nodeId}
	 */
	public final Long @Nullable [] getNodeIds() {
		return nodeIds;
	}

	/**
	 * Set the node IDs.
	 *
	 * @param nodeIds
	 *        the node IDs to set
	 */
	public final void setNodeIds(Long @Nullable [] nodeIds) {
		this.nodeIds = nodeIds;
	}

	/**
	 * Get the instruction ID.
	 *
	 * @return the ID of the instruction to match
	 */
	public final @Nullable Long getInstructionId() {
		return instructionId;
	}

	/**
	 * Set the instruction ID.
	 *
	 * @param instructionId
	 *        the instruction ID to set
	 */
	public final void setInstructionId(@Nullable Long instructionId) {
		this.instructionId = instructionId;
	}

	/**
	 * Get the instruction IDs.
	 *
	 * @return the IDs of the instructions to match, which take precedence over
	 *         {@code instructionId}
	 */
	public final Long @Nullable [] getInstructionIds() {
		return instructionIds;
	}

	/**
	 * Set the instruction IDs.
	 *
	 * @param instructionIds
	 *        the instruction IDs to set
	 */
	public final void setInstructionIds(Long @Nullable [] instructionIds) {
		this.instructionIds = instructionIds;
	}

	/**
	 * Get the states.
	 *
	 * @return the states to match, or {@code null} for any state
	 */
	public final @Nullable List<InstructionState> getStates() {
		return states;
	}

	/**
	 * Set the states.
	 *
	 * @param states
	 *        the states to set
	 */
	public final void setStates(@Nullable List<InstructionState> states) {
		this.states = states;
	}

	/**
	 * Get the start date.
	 *
	 * @return the inclusive instruction date to match from
	 */
	public final @Nullable Instant getStartDate() {
		return startDate;
	}

	/**
	 * Set the start date.
	 *
	 * @param startDate
	 *        the start date to set
	 */
	public final void setStartDate(@Nullable Instant startDate) {
		this.startDate = startDate;
	}

	/**
	 * Get the end date.
	 *
	 * @return the exclusive instruction date to match to
	 */
	public final @Nullable Instant getEndDate() {
		return endDate;
	}

	/**
	 * Set the end date.
	 *
	 * @param endDate
	 *        the end date to set
	 */
	public final void setEndDate(@Nullable Instant endDate) {
		this.endDate = endDate;
	}

}
