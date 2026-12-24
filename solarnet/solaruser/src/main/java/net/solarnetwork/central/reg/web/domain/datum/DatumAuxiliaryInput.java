/* ==================================================================
 * DatumAuxiliaryInput.java - 24/12/2026 8:36:45 pm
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

import org.jspecify.annotations.Nullable;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.datum.domain.GeneralNodeDatumAuxiliary;
import net.solarnetwork.central.datum.v2.support.DatumJsonUtils;
import net.solarnetwork.domain.datum.DatumSamples;
import net.solarnetwork.domain.datum.GeneralDatumMetadata;

/**
 * A datum auxiliary record, from JSON or a form.
 *
 * <p>
 * A form can provide the samples and metadata as JSON text. The API
 * documentation of the form is in {@link DatumAuxiliaryFormParameters}.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "DatumAuxiliaryInput", description = "A datum auxiliary record to save.")
@JsonPropertyOrder({ "created", "nodeId", "sourceId", "type", "notes", "final", "start", "meta" })
public class DatumAuxiliaryInput extends DatumAuxiliaryIdInput {

	@Schema(description = DatumApiDocs.SAMPLES_FINAL,
			implementation = DatumAuxiliarySamplesResponse.class)
	private @Nullable DatumSamples samplesFinal;

	@Schema(description = DatumApiDocs.SAMPLES_START,
			implementation = DatumAuxiliarySamplesResponse.class)
	private @Nullable DatumSamples samplesStart;

	@Schema(description = DatumApiDocs.NOTES, example = "Meter replaced.")
	private @Nullable String notes;

	@Schema(description = DatumApiDocs.METADATA)
	private @Nullable GeneralDatumMetadata meta;

	/**
	 * Constructor.
	 */
	public DatumAuxiliaryInput() {
		super();
	}

	/**
	 * Create an entity from this validated input.
	 *
	 * @return the new entity
	 */
	public final GeneralNodeDatumAuxiliary toEntity() {
		final GeneralNodeDatumAuxiliary result = new GeneralNodeDatumAuxiliary(toId(), samplesFinal,
				samplesStart);
		result.setNotes(notes);
		result.setMeta(meta);
		return result;
	}

	private static <T> @Nullable T fromJson(@Nullable String json, Class<T> type) {
		// invalid JSON must be refused: ignoring it would save a record without its samples
		return (json != null && !json.isBlank()
				? DatumJsonUtils.DATUM_JSON_OBJECT_MAPPER.readValue(json, type)
				: null);
	}

	/**
	 * Get the samples immediately before the event date.
	 *
	 * @return the samples
	 */
	@JsonProperty("final")
	public final @Nullable DatumSamples getSamplesFinal() {
		return samplesFinal;
	}

	/**
	 * Set the samples immediately before the event date.
	 *
	 * @param samplesFinal
	 *        the samples to set
	 */
	@JsonProperty("final")
	public final void setSamplesFinal(@Nullable DatumSamples samplesFinal) {
		this.samplesFinal = samplesFinal;
	}

	/**
	 * Set the samples immediately before the event date, as JSON.
	 *
	 * @param json
	 *        the samples to set, as JSON
	 */
	@Schema(hidden = true)
	public final void setSampleJsonFinal(@Nullable String json) {
		this.samplesFinal = fromJson(json, DatumSamples.class);
	}

	/**
	 * Get the samples at the event date.
	 *
	 * @return the samples
	 */
	@JsonProperty("start")
	public final @Nullable DatumSamples getSamplesStart() {
		return samplesStart;
	}

	/**
	 * Set the samples at the event date.
	 *
	 * @param samplesStart
	 *        the samples to set
	 */
	@JsonProperty("start")
	public final void setSamplesStart(@Nullable DatumSamples samplesStart) {
		this.samplesStart = samplesStart;
	}

	/**
	 * Set the samples at the event date, as JSON.
	 *
	 * @param json
	 *        the samples to set, as JSON
	 */
	@Schema(hidden = true)
	public final void setSampleJsonStart(@Nullable String json) {
		this.samplesStart = fromJson(json, DatumSamples.class);
	}

	/**
	 * Get the notes.
	 *
	 * @return the notes
	 */
	public final @Nullable String getNotes() {
		return notes;
	}

	/**
	 * Set the notes.
	 *
	 * @param notes
	 *        the notes to set
	 */
	public final void setNotes(@Nullable String notes) {
		this.notes = notes;
	}

	/**
	 * Get the metadata.
	 *
	 * @return the metadata
	 */
	public final @Nullable GeneralDatumMetadata getMeta() {
		return meta;
	}

	/**
	 * Set the metadata.
	 *
	 * @param meta
	 *        the metadata to set
	 */
	public final void setMeta(@Nullable GeneralDatumMetadata meta) {
		this.meta = meta;
	}

	/**
	 * Set the metadata, as JSON.
	 *
	 * @param json
	 *        the metadata to set, as JSON
	 */
	@Schema(hidden = true)
	public final void setMetaJson(@Nullable String json) {
		this.meta = fromJson(json, GeneralDatumMetadata.class);
	}

}
