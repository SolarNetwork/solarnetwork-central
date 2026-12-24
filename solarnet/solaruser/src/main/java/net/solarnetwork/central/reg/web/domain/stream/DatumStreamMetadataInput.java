/* ==================================================================
 * DatumStreamMetadataInput.java - 24/12/2026 11:52:14 am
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

package net.solarnetwork.central.reg.web.domain.stream;

import java.util.Arrays;
import java.util.List;
import org.hibernate.validator.constraints.UniqueElements;
import org.jspecify.annotations.Nullable;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * Node and source IDs and property names to set on a datum stream, from a form.
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "DatumStreamMetadataInput", description = """
		The IDs and datum property names to set on a datum stream. At least one field is required.""")
@JsonPropertyOrder({ "nodeId", "sourceId", "i", "a", "s" })
public class DatumStreamMetadataInput extends DatumStreamMetadataIdsInput {

	// the lists are documented as delimited text, because API clients can fill in an
	// array form field with JSON text, whose brackets and quotes would be saved

	// a name cannot repeat in a list, as that merges two properties into one, and drops
	// the values of one of them from any aggregate that has both

	@Schema(implementation = String.class, description = """
			The instantaneous datum property names, as a comma-delimited list in order: at least as
			many as the stream has now. Omit to leave them unchanged.""",
			example = "watts,voltage,current")
	@UniqueElements
	private @Nullable List<@NotBlank String> i;

	@Schema(implementation = String.class, description = """
			The accumulating datum property names, as a comma-delimited list in order: at least as
			many as the stream has now. Omit to leave them unchanged.""", example = "wattHours")
	@UniqueElements
	private @Nullable List<@NotBlank String> a;

	@Schema(implementation = String.class, description = """
			The status datum property names, as a comma-delimited list in order: at least as many as
			the stream has now. Omit to leave them unchanged.""", example = "phase")
	@UniqueElements
	private @Nullable List<@NotBlank String> s;

	/**
	 * Constructor.
	 */
	public DatumStreamMetadataInput() {
		super();
	}

	/**
	 * Get the instantaneous property names.
	 *
	 * @return the names, or {@code null} to leave them unchanged
	 */
	public final String @Nullable [] getI() {
		return (i != null ? i.toArray(String[]::new) : null);
	}

	/**
	 * Set the instantaneous property names.
	 *
	 * @param i
	 *        the names to set, or {@code null} to leave them unchanged
	 */
	public final void setI(String @Nullable [] i) {
		this.i = (i != null ? Arrays.asList(i) : null);
	}

	/**
	 * Get the accumulating property names.
	 *
	 * @return the names, or {@code null} to leave them unchanged
	 */
	public final String @Nullable [] getA() {
		return (a != null ? a.toArray(String[]::new) : null);
	}

	/**
	 * Set the accumulating property names.
	 *
	 * @param a
	 *        the names to set, or {@code null} to leave them unchanged
	 */
	public final void setA(String @Nullable [] a) {
		this.a = (a != null ? Arrays.asList(a) : null);
	}

	/**
	 * Get the status property names.
	 *
	 * @return the names, or {@code null} to leave them unchanged
	 */
	public final String @Nullable [] getS() {
		return (s != null ? s.toArray(String[]::new) : null);
	}

	/**
	 * Set the status property names.
	 *
	 * @param s
	 *        the names to set, or {@code null} to leave them unchanged
	 */
	public final void setS(String @Nullable [] s) {
		this.s = (s != null ? Arrays.asList(s) : null);
	}

}
