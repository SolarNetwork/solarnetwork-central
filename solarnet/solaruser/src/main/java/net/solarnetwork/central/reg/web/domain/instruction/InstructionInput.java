/* ==================================================================
 * InstructionInput.java - 25/12/2026 10:33:20 am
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
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import net.solarnetwork.central.instructor.domain.Instruction;
import net.solarnetwork.central.instructor.domain.InstructionParameter;

/**
 * An instruction to queue, from a form.
 *
 * <p>
 * The API documentation of the form is in {@link NodeInstructionFormParameters}
 * and {@link TopicInstructionFormParameters}.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
public class InstructionInput {

	@NotBlank
	@Size(max = 128)
	private @Nullable String topic;

	private @Nullable Instant instructionDate;

	private @Nullable Instant expirationDate;

	private @Nullable List<@Valid InstructionParameterInput> parameters;

	/**
	 * Constructor.
	 */
	public InstructionInput() {
		super();
	}

	/**
	 * Create from an instruction, to validate it.
	 *
	 * @param instruction
	 *        the instruction to copy the values of
	 */
	protected InstructionInput(Instruction instruction) {
		super();
		this.topic = instruction.getTopic();
		this.instructionDate = instruction.getInstructionDate();
		this.expirationDate = instruction.getExpirationDate();
		final List<InstructionParameter> params = instruction.getParameters();
		if ( params != null ) {
			this.parameters = params.stream().map(InstructionParameterInput::new).toList();
		}
	}

	/**
	 * Create an instruction from this validated input.
	 *
	 * @return the new instruction
	 */
	public final Instruction toInstruction() {
		final Instruction result = new Instruction(topic, instructionDate);
		result.setExpirationDate(expirationDate);
		if ( parameters != null ) {
			result.setParameters(
					parameters.stream().map(InstructionParameterInput::toParameter).toList());
		}
		return result;
	}

	/**
	 * Get the topic.
	 *
	 * @return the topic
	 */
	public final @Nullable String getTopic() {
		return topic;
	}

	/**
	 * Set the topic.
	 *
	 * @param topic
	 *        the topic to set
	 */
	public final void setTopic(@Nullable String topic) {
		this.topic = topic;
	}

	/**
	 * Get the instruction date.
	 *
	 * @return the date, or {@code null} for the date the instruction is queued
	 */
	public final @Nullable Instant getInstructionDate() {
		return instructionDate;
	}

	/**
	 * Set the instruction date.
	 *
	 * @param instructionDate
	 *        the date to set
	 */
	public final void setInstructionDate(@Nullable Instant instructionDate) {
		this.instructionDate = instructionDate;
	}

	/**
	 * Get the expiration date.
	 *
	 * @return the date the instruction expires, or {@code null} to never expire
	 */
	public final @Nullable Instant getExpirationDate() {
		return expirationDate;
	}

	/**
	 * Set the expiration date.
	 *
	 * @param expirationDate
	 *        the date to set
	 */
	public final void setExpirationDate(@Nullable Instant expirationDate) {
		this.expirationDate = expirationDate;
	}

	/**
	 * Get the parameters.
	 *
	 * @return the parameters
	 */
	public final @Nullable List<InstructionParameterInput> getParameters() {
		return parameters;
	}

	/**
	 * Set the parameters.
	 *
	 * @param parameters
	 *        the parameters to set
	 */
	public final void setParameters(@Nullable List<InstructionParameterInput> parameters) {
		this.parameters = parameters;
	}

}
