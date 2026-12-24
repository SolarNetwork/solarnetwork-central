/* ==================================================================
 * DatumAuxiliaryMove.java - 28/02/2019 9:56:50 am
 *
 * Copyright 2019 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.reg.web.domain;

import org.jspecify.annotations.Nullable;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import net.solarnetwork.central.reg.web.domain.datum.DatumAuxiliaryIdInput;
import net.solarnetwork.central.reg.web.domain.datum.DatumAuxiliaryInput;

/**
 * DTO for a datum auxiliary move operation.
 *
 * @author matt
 * @version 1.1
 * @since 1.37
 */
@SuppressWarnings("MultipleNullnessAnnotations")
@Schema(name = "DatumAuxiliaryMoveInput",
		description = "The ID of a datum auxiliary record to move, and the record to replace it with.")
public class DatumAuxiliaryMove {

	@Schema(description = "The ID of the record to move.")
	@NotNull
	@Valid
	private @Nullable DatumAuxiliaryIdInput from;

	@Schema(description = """
			The record to save in its place, with all of its properties: none are copied from the moved
			record.""")
	@NotNull
	@Valid
	private @Nullable DatumAuxiliaryInput to;

	/**
	 * Get the ID of the record to move.
	 *
	 * @return the ID
	 */
	public final @Nullable DatumAuxiliaryIdInput getFrom() {
		return from;
	}

	/**
	 * Set the ID of the record to move.
	 *
	 * @param from
	 *        the ID to set
	 */
	public final void setFrom(@Nullable DatumAuxiliaryIdInput from) {
		this.from = from;
	}

	/**
	 * Get the record to replace the moved record with.
	 *
	 * @return the record
	 */
	public final @Nullable DatumAuxiliaryInput getTo() {
		return to;
	}

	/**
	 * Set the record to replace the moved record with.
	 *
	 * @param to
	 *        the record to set
	 */
	public final void setTo(@Nullable DatumAuxiliaryInput to) {
		this.to = to;
	}

}
