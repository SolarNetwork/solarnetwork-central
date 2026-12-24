/* ==================================================================
 * DatumAuxiliaryMoveFormParameters.java - 25/12/2026 7:03:23 am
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
import net.solarnetwork.central.reg.web.domain.DatumAuxiliaryMove;

/**
 * The form fields of a datum auxiliary record move.
 *
 * <p>
 * This is an API documentation type only: nothing implements it. A
 * {@link DatumAuxiliaryMove} is bound from these fields.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "DatumAuxiliaryMoveFormParameters", description = """
		The ID of a datum auxiliary record to move, and the record to replace it with, with its samples
		and metadata as JSON text.""")
@JsonPropertyOrder({ "from.created", "from.nodeId", "from.sourceId", "from.type", "to.created",
		"to.nodeId", "to.sourceId", "to.type", "to.notes", "to.sampleJsonFinal", "to.sampleJsonStart",
		"to.metaJson" })
public interface DatumAuxiliaryMoveFormParameters {

	/**
	 * Get the event date of the record to move.
	 *
	 * @return the value
	 */
	@JsonProperty("from.created")
	@Schema(description = "The event date of the record to move, " + DatumApiDocs.EVENT_DATE_FORM,
			requiredMode = Schema.RequiredMode.REQUIRED, example = "2026-12-24 02:30:00Z")
	String getFromCreated();

	/**
	 * Get the node ID of the record to move.
	 *
	 * @return the value
	 */
	@JsonProperty("from.nodeId")
	@Schema(description = "The node ID of the record to move.",
			requiredMode = Schema.RequiredMode.REQUIRED, example = "123")
	Long getFromNodeId();

	/**
	 * Get the source ID of the record to move.
	 *
	 * @return the value
	 */
	@JsonProperty("from.sourceId")
	@Schema(description = "The source ID of the record to move.",
			requiredMode = Schema.RequiredMode.REQUIRED, maxLength = 64, example = "/meter/1")
	String getFromSourceId();

	/**
	 * Get the type of the record to move.
	 *
	 * @return the value
	 */
	@JsonProperty("from.type")
	@Schema(description = "The " + DatumApiDocs.AUXILIARY_TYPE_LINK + " of the record to move.",
			allowableValues = { "Annotation", "Flag", "Mark", "Note", "Reset" }, defaultValue = "Reset")
	String getFromType();

	/**
	 * Get the event date of the new record.
	 *
	 * @return the value
	 */
	@JsonProperty("to.created")
	@Schema(description = "The event date of the new record, in the same form as `from.created`.",
			requiredMode = Schema.RequiredMode.REQUIRED, example = "2026-12-24 02:45:00Z")
	String getToCreated();

	/**
	 * Get the node ID of the new record.
	 *
	 * @return the value
	 */
	@JsonProperty("to.nodeId")
	@Schema(description = "The node ID of the new record.", requiredMode = Schema.RequiredMode.REQUIRED,
			example = "123")
	Long getToNodeId();

	/**
	 * Get the source ID of the new record.
	 *
	 * @return the value
	 */
	@JsonProperty("to.sourceId")
	@Schema(description = """
			The source ID of the new record. The node must have a datum stream with this exact source
			ID.""", requiredMode = Schema.RequiredMode.REQUIRED, maxLength = 64, example = "/meter/1")
	String getToSourceId();

	/**
	 * Get the type of the new record.
	 *
	 * @return the value
	 */
	@JsonProperty("to.type")
	@Schema(description = "The " + DatumApiDocs.AUXILIARY_TYPE_LINK + " of the new record.",
			allowableValues = { "Annotation", "Flag", "Mark", "Note", "Reset" }, defaultValue = "Reset")
	String getToType();

	/**
	 * Get the notes of the new record.
	 *
	 * @return the value
	 */
	@JsonProperty("to.notes")
	@Schema(description = DatumApiDocs.NOTES, example = "Meter replaced.")
	String getToNotes();

	/**
	 * Get the samples immediately before the event date of the new record.
	 *
	 * @return the value
	 */
	@JsonProperty("to.sampleJsonFinal")
	@Schema(description = DatumApiDocs.SAMPLES_FINAL + DatumApiDocs.JSON_TEXT_NOTE,
			example = DatumApiDocs.SAMPLES_FINAL_EXAMPLE)
	String getToSampleJsonFinal();

	/**
	 * Get the samples at the event date of the new record.
	 *
	 * @return the value
	 */
	@JsonProperty("to.sampleJsonStart")
	@Schema(description = DatumApiDocs.SAMPLES_START + DatumApiDocs.JSON_TEXT_NOTE,
			example = DatumApiDocs.SAMPLES_START_EXAMPLE)
	String getToSampleJsonStart();

	/**
	 * Get the metadata of the new record.
	 *
	 * @return the value
	 */
	@JsonProperty("to.metaJson")
	@Schema(description = DatumApiDocs.METADATA + DatumApiDocs.JSON_TEXT_NOTE,
			example = DatumApiDocs.METADATA_EXAMPLE)
	String getToMetaJson();

}
