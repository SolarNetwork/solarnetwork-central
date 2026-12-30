/* ==================================================================
 * CloudDatumAuxiliaryResponse.java - 31/12/2026 8:00:00 am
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

package net.solarnetwork.central.reg.web.domain.c2c;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.reg.web.domain.GeneralMetadataResponse;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;

/**
 * A note that a validation made about the datum of a cloud datum stream.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "CloudDatumAuxiliary", description = """
		A note that a validation made about the datum of a cloud datum stream.""")
@JsonPropertyOrder({ "type", "kind", "objectId", "sourceId", "timestamp", "notes", "metadata" })
public interface CloudDatumAuxiliaryResponse {

	/**
	 * Get the type.
	 *
	 * @return the value
	 */
	@Schema(description = "The type of the record.", allowableValues = "Mark", example = "Mark")
	String getType();

	/**
	 * Get the kind.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The kind of datum stream: `n` for a node, or `l` for a location.""",
			allowableValues = { "n", "l" }, example = "n")
	String getKind();

	/**
	 * Get the object ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The node ID or location ID.", example = "123")
	Long getObjectId();

	/**
	 * Get the source ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The source ID.", example = "/METER/1")
	String getSourceId();

	/**
	 * Get the date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the note is about, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-31 01:30:00Z")
	String getTimestamp();

	/**
	 * Get the notes.
	 *
	 * @return the value
	 */
	@Schema(description = "What was found.", example = "Time gap")
	String getNotes();

	/**
	 * Get the metadata.
	 *
	 * @return the value
	 */
	@Schema(description = "Details of what was found.")
	GeneralMetadataResponse getMetadata();

}
