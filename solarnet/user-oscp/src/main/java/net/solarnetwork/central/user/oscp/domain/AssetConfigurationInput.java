/* ==================================================================
 * AssetConfigurationInput.java - 15/08/2022 12:54:42 pm
 *
 * Copyright 2022 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.user.oscp.domain;

import static java.time.Instant.now;
import static net.solarnetwork.central.domain.EntityConstants.SOURCE_ID_MAX_LENGTH;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import org.jspecify.annotations.Nullable;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.oscp.domain.AssetCategory;
import net.solarnetwork.central.oscp.domain.AssetConfiguration;
import net.solarnetwork.central.oscp.domain.CapacityGroupConfiguration;
import net.solarnetwork.central.oscp.domain.OscpRole;
import net.solarnetwork.central.oscp.domain.Phase;

/**
 * DTO for asset configuration.
 *
 * @author matt
 * @version 1.1
 */
@SuppressWarnings("MultipleNullnessAnnotations")
@Schema(name = "OscpAssetInput", description = """
		An asset of a capacity group to save. Its measurements are sent even if it is not `enabled`.
		SolarNetwork does not use its `serviceProps`.""")
public class AssetConfigurationInput extends BaseOscpConfigurationInput<AssetConfiguration> {

	@Schema(description = "The ID of the capacity group that the asset belongs to.", example = "1")
	@NotNull
	private @Nullable Long capacityGroupId;

	@Schema(description = """
			The identifier of the asset in OSCP messages. It must be unique within the group.""",
			example = "XYZ.ABC.123")
	@NotNull
	@NotBlank
	@Size(max = 64)
	private @Nullable String identifier;

	@Schema(description = "The system of the group that the measurements are sent to.",
			allowableValues = { "CapacityProvider", "CapacityOptimizer" }, example = "CapacityProvider")
	@NotNull
	private @Nullable OscpRole audience;

	@Schema(description = """
			The ID of the node of the datum stream with the measurements. The account must own the
			node.""", example = "101")
	@NotNull
	private @Nullable Long nodeId;

	@Schema(description = "The source ID of the datum stream with the measurements.",
			example = "charger/1")
	@NotNull
	@NotBlank
	@Size(max = SOURCE_ID_MAX_LENGTH)
	private @Nullable String sourceId;

	@Schema(description = "The kind of asset.", example = "Charging")
	@NotNull
	private @Nullable AssetCategory category;

	@Schema(description = """
			The AC phase that is measured, or `All` for the sum or average of all three.""",
			example = "All")
	@NotNull
	private @Nullable Phase phase;

	@Schema(description = "How to measure instantaneous values, such as power.")
	@Valid
	private @Nullable AssetInstantaneousDatumConfigurationInput instantaneous;

	@Schema(description = "How to measure energy.")
	@Valid
	private @Nullable AssetEnergyDatumConfigurationInput energy;

	@SuppressWarnings("NullAway")
	@Override
	public AssetConfiguration toEntity(UserLongCompositePK id) {
		AssetConfiguration conf = new AssetConfiguration(requireNonNullArgument(id, "id"), now(),
				getName(), capacityGroupId, identifier, audience, nodeId, sourceId, category);
		populateConfiguration(conf);
		return conf;
	}

	@SuppressWarnings("NullAway")
	@Override
	protected void populateConfiguration(AssetConfiguration conf) {
		super.populateConfiguration(conf);
		conf.setCapacityGroupId(capacityGroupId);
		conf.setIdentifier(identifier);
		conf.setAudience(audience);
		conf.setNodeId(nodeId);
		conf.setSourceId(sourceId);
		conf.setCategory(category);
		conf.setPhase(phase);
		if ( instantaneous != null ) {
			conf.setInstantaneous(instantaneous.toEntity());
		}
		if ( energy != null ) {
			conf.setEnergy(energy.toEntity());
		}
	}

	/**
	 * Get the Capacity Group ID.
	 *
	 * @return the ID of the {@link CapacityGroupConfiguration} associated with
	 *         this entity
	 */
	public final @Nullable Long getCapacityGroupId() {
		return capacityGroupId;
	}

	/**
	 * Set the Capacity Group ID.
	 *
	 * @param capacityGroupId
	 *        the ID of the capacity group to set
	 */
	public final void setCapacityGroupId(@Nullable Long capacityGroupId) {
		this.capacityGroupId = capacityGroupId;
	}

	/**
	 * Get an identifier.
	 *
	 * @return the identifier
	 */
	public final @Nullable String getIdentifier() {
		return identifier;
	}

	/**
	 * Set an identifier.
	 *
	 * @param identifier
	 *        the identifier to set
	 */
	public final void setIdentifier(@Nullable String identifier) {
		this.identifier = identifier;
	}

	/**
	 * Get the audience.
	 *
	 * @return the audience
	 */
	public final @Nullable OscpRole getAudience() {
		return audience;
	}

	/**
	 * Set the audience.
	 *
	 * @param audience
	 *        the audience to set
	 * @throws IllegalArgumentException
	 *         if {@code audience} is {@code null} or not supported
	 */
	@SuppressWarnings("StatementSwitchToExpressionSwitch")
	public final void setAudience(@Nullable OscpRole audience) {
		switch (requireNonNullArgument(audience, "audience")) {
			case CapacityProvider:
			case CapacityOptimizer:
				this.audience = audience;
				break;

			default:
				throw new IllegalArgumentException("Audience [%s] not supported.".formatted(audience));
		}
	}

	/**
	 * Get the datum stream node ID.
	 *
	 * @return the nodeId the node ID
	 */
	public final @Nullable Long getNodeId() {
		return nodeId;
	}

	/**
	 * Set the datum stream node ID.
	 *
	 * @param nodeId
	 *        the node ID to set
	 */
	public final void setNodeId(@Nullable Long nodeId) {
		this.nodeId = nodeId;
	}

	/**
	 * Get the datum stream source ID.
	 *
	 * @return the source ID
	 */
	public final @Nullable String getSourceId() {
		return sourceId;
	}

	/**
	 * Set the datum stream source ID.
	 *
	 * @param sourceId
	 *        the source ID to set
	 */
	public final void setSourceId(@Nullable String sourceId) {
		this.sourceId = sourceId;
	}

	/**
	 * Get the asset category.
	 *
	 * @return the category
	 */
	public final @Nullable AssetCategory getCategory() {
		return category;
	}

	/**
	 * Set the asset category.
	 *
	 * @param category
	 *        the category to set
	 */
	public final void setCategory(@Nullable AssetCategory category) {
		this.category = category;
	}

	/**
	 * Get the phase.
	 *
	 * @return the phase
	 */
	public final @Nullable Phase getPhase() {
		return phase;
	}

	/**
	 * Set the phase.
	 *
	 * @param phase
	 *        the phase to set
	 */
	public final void setPhase(@Nullable Phase phase) {
		this.phase = phase;
	}

	/**
	 * Get the instantaneous configuration.
	 *
	 * @return the configuration
	 */
	public final @Nullable AssetInstantaneousDatumConfigurationInput getInstantaneous() {
		return instantaneous;
	}

	/**
	 * Set the instantaneous configuration
	 *
	 * @param instantaneous
	 *        the configuration to set
	 */
	public final void setInstantaneous(
			@Nullable AssetInstantaneousDatumConfigurationInput instantaneous) {
		this.instantaneous = instantaneous;
	}

	/**
	 * Get the energy configuration.
	 *
	 * @return the configuration
	 */
	public final @Nullable AssetEnergyDatumConfigurationInput getEnergy() {
		return energy;
	}

	/**
	 * Set the energy configuration.
	 *
	 * @param energy
	 *        the configuration to set
	 */
	public final void setEnergy(@Nullable AssetEnergyDatumConfigurationInput energy) {
		this.energy = energy;
	}

}
