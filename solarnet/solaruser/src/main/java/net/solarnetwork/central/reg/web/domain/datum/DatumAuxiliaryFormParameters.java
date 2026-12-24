/* ==================================================================
 * DatumAuxiliaryFormParameters.java - 25/12/2026 7:03:23 am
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

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * The form fields of a datum auxiliary record.
 *
 * <p>
 * This is an API documentation type only: nothing implements it. A
 * {@link DatumAuxiliaryInput} is bound from these fields.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "DatumAuxiliaryFormParameters",
		description = "A datum auxiliary record to save, with its samples and metadata as JSON text.")
@JsonPropertyOrder({ "created", "nodeId", "sourceId", "type", "notes", "sampleJsonFinal",
		"sampleJsonStart", "metaJson" })
public interface DatumAuxiliaryFormParameters {

	/**
	 * Get the event date.
	 *
	 * @return the value
	 */
	@Schema(description = DatumApiDocs.EVENT_DATE, requiredMode = Schema.RequiredMode.REQUIRED,
			example = "2026-12-24 02:30:00Z")
	String getCreated();

	/**
	 * Get the node ID.
	 *
	 * @return the value
	 */
	@Schema(description = DatumApiDocs.NODE_ID, requiredMode = Schema.RequiredMode.REQUIRED,
			example = "123")
	Long getNodeId();

	/**
	 * Get the source ID.
	 *
	 * @return the value
	 */
	@Schema(description = DatumApiDocs.SOURCE_ID, requiredMode = Schema.RequiredMode.REQUIRED,
			maxLength = 64, example = "/meter/1")
	String getSourceId();

	/**
	 * Get the type.
	 *
	 * @return the value
	 */
	@Schema(description = DatumApiDocs.AUXILIARY_TYPE,
			allowableValues = { "Annotation", "Flag", "Mark", "Note", "Reset" }, defaultValue = "Reset")
	String getType();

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
	@Schema(description = DatumApiDocs.SAMPLES_FINAL + DatumApiDocs.JSON_TEXT_NOTE,
			example = DatumApiDocs.SAMPLES_FINAL_EXAMPLE)
	String getSampleJsonFinal();

	/**
	 * Get the samples at the event date.
	 *
	 * @return the value
	 */
	@Schema(description = DatumApiDocs.SAMPLES_START + DatumApiDocs.JSON_TEXT_NOTE,
			example = DatumApiDocs.SAMPLES_START_EXAMPLE)
	String getSampleJsonStart();

	/**
	 * Get the metadata.
	 *
	 * @return the value
	 */
	@Schema(description = DatumApiDocs.METADATA + DatumApiDocs.JSON_TEXT_NOTE,
			example = DatumApiDocs.METADATA_EXAMPLE)
	String getMetaJson();

}
