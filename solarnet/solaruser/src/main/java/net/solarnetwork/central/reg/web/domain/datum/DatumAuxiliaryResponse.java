/* ==================================================================
 * DatumAuxiliaryResponse.java - 25/12/2026 7:03:23 am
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

package net.solarnetwork.central.reg.web.domain.datum;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.reg.web.domain.GeneralMetadataResponse;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;

/**
 * A datum auxiliary record.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "DatumAuxiliary",
		description = "A datum auxiliary record: an event at a specific point in time of a datum stream.")
@JsonPropertyOrder({ "created", "nodeId", "sourceId", "type", "updated", "notes", "final", "start",
		"meta" })
public interface DatumAuxiliaryResponse {

	/**
	 * Get the event date.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The event date, in `yyyy-MM-dd HH:mm:ss.SSSSSS'Z'` form in the UTC time zone, without the
			fraction of a second when it is zero.""", example = "2026-12-24 02:30:00Z")
	String getCreated();

	/**
	 * Get the node ID.
	 *
	 * @return the value
	 */
	@Schema(description = DatumApiDocs.NODE_ID, example = "123")
	Long getNodeId();

	/**
	 * Get the source ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The source ID.", example = "/meter/1")
	String getSourceId();

	/**
	 * Get the type.
	 *
	 * @return the value
	 */
	@Schema(description = DatumApiDocs.AUXILIARY_TYPE,
			allowableValues = { "Annotation", "Flag", "Mark", "Note", "Reset" }, example = "Reset")
	String getType();

	/**
	 * Get the modification date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the record was last saved, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-24 17:59:48.811355Z")
	String getUpdated();

	/**
	 * Get the notes.
	 *
	 * @return the value
	 */
	@Schema(description = DatumApiDocs.NOTES, example = "Meter replaced.")
	String getNotes();

	/**
	 * Get the samples immediately before the event date.
	 *
	 * @return the value
	 */
	@JsonProperty("final")
	@Schema(description = """
			The property values of the datum stream immediately before the event date, such as the last
			reading of a meter that was replaced.""")
	DatumAuxiliarySamplesResponse getSamplesFinal();

	/**
	 * Get the samples at the event date.
	 *
	 * @return the value
	 */
	@JsonProperty("start")
	@Schema(description = """
			The property values of the datum stream at the event date, such as the first reading of a new
			meter.""")
	DatumAuxiliarySamplesResponse getSamplesStart();

	/**
	 * Get the metadata.
	 *
	 * @return the value
	 */
	@Schema(description = DatumApiDocs.METADATA)
	GeneralMetadataResponse getMeta();

}
