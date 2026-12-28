/* ==================================================================
 * DatumImportConfigurationInput.java - 29/12/2026 7:30:00 am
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

package net.solarnetwork.central.reg.web.domain.imp;

import static net.solarnetwork.util.ObjectUtils.nonnull;
import org.jspecify.annotations.Nullable;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import net.solarnetwork.central.datum.imp.domain.BasicConfiguration;

/**
 * The configuration of a datum import job.
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "DatumImportConfigurationInput", description = "The configuration of an import.")
@JsonPropertyOrder({ "name", "stage", "batchSize", "groupKey", "inputConfiguration" })
@SuppressWarnings("MultipleNullnessAnnotations")
public class DatumImportConfigurationInput {

	@Schema(description = ImportApiDocs.NAME, requiredMode = Schema.RequiredMode.REQUIRED,
			example = "Meter history")
	@NotNull
	private @Nullable String name;

	@Schema(description = """
			`true` to stage the job, so it can be previewed and does not run until it is confirmed, or
			`false` to run it without that. It has no effect in an update.""",
			requiredMode = Schema.RequiredMode.REQUIRED, example = "true")
	@NotNull
	private @Nullable Boolean stage;

	@Schema(description = ImportApiDocs.BATCH_SIZE, example = "1000")
	private @Nullable Integer batchSize;

	@Schema(description = ImportApiDocs.GROUP_KEY + " " + """
			If left out, a new job gets a key of its own, and an updated one keeps the key it has.""",
			example = "meter-1")
	private @Nullable String groupKey;

	@Schema(description = "How to read the data to import.", requiredMode = Schema.RequiredMode.REQUIRED)
	@NotNull
	@Valid
	private @Nullable DatumImportFormatConfigurationInput inputConfiguration;

	/**
	 * Constructor.
	 */
	public DatumImportConfigurationInput() {
		super();
	}

	/**
	 * Create a configuration from this validated input.
	 *
	 * @param userId
	 *        the ID of the user that owns the configuration
	 * @return the new configuration
	 */
	public final BasicConfiguration toConfiguration(Long userId) {
		final BasicConfiguration result = new BasicConfiguration(nonnull(name, "Name"),
				nonnull(stage, "Stage"), batchSize);
		result.setGroupKey(groupKey);
		if ( inputConfiguration != null ) {
			result.setInputConfiguration(inputConfiguration.toConfiguration(userId));
		}
		return result;
	}

	/**
	 * Get the name.
	 *
	 * @return the name
	 */
	public final @Nullable String getName() {
		return name;
	}

	/**
	 * Set the name.
	 *
	 * @param name
	 *        the name to set
	 */
	public final void setName(@Nullable String name) {
		this.name = name;
	}

	/**
	 * Get the stage flag.
	 *
	 * @return {@code true} to stage the job, instead of queueing it
	 */
	public final @Nullable Boolean getStage() {
		return stage;
	}

	/**
	 * Set the stage flag.
	 *
	 * @param stage
	 *        {@code true} to stage the job, instead of queueing it
	 */
	public final void setStage(@Nullable Boolean stage) {
		this.stage = stage;
	}

	/**
	 * Get the batch size.
	 *
	 * @return the batch size
	 */
	public final @Nullable Integer getBatchSize() {
		return batchSize;
	}

	/**
	 * Set the batch size.
	 *
	 * @param batchSize
	 *        the batch size to set
	 */
	public final void setBatchSize(@Nullable Integer batchSize) {
		this.batchSize = batchSize;
	}

	/**
	 * Get the group key.
	 *
	 * @return the group key
	 */
	public final @Nullable String getGroupKey() {
		return groupKey;
	}

	/**
	 * Set the group key.
	 *
	 * @param groupKey
	 *        the group key to set
	 */
	public final void setGroupKey(@Nullable String groupKey) {
		this.groupKey = groupKey;
	}

	/**
	 * Get the input format configuration.
	 *
	 * @return the configuration
	 */
	public final @Nullable DatumImportFormatConfigurationInput getInputConfiguration() {
		return inputConfiguration;
	}

	/**
	 * Set the input format configuration.
	 *
	 * @param inputConfiguration
	 *        the configuration to set
	 */
	public final void setInputConfiguration(
			@Nullable DatumImportFormatConfigurationInput inputConfiguration) {
		this.inputConfiguration = inputConfiguration;
	}

}
