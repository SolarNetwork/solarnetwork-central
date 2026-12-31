/* ==================================================================
 * OcppChargerSettingsInput.java - 31/12/2026 5:04:00 pm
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

package net.solarnetwork.central.reg.web.domain.ocpp;

import static net.solarnetwork.util.ObjectUtils.nonnull;
import org.jspecify.annotations.Nullable;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import net.solarnetwork.central.ocpp.domain.ChargePointSettings;

/**
 * OCPP settings of a charger to save.
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("MultipleNullnessAnnotations")
@Schema(name = "OcppChargerSettingsInput", description = "OCPP settings of a charger to save.")
public class OcppChargerSettingsInput {

	@Schema(description = "The ID of the charger to save the settings of.", example = "2")
	@NotNull
	private @Nullable Long chargePointId;

	@Schema(description = OcppApiDocs.USER_ID_INPUT, example = "123")
	@NotNull
	private @Nullable Long userId;

	@Schema(description = OcppApiDocs.PUBLISH_SOLARIN + " It is `true` if left out.", example = "true")
	private boolean publishToSolarIn = true;

	@Schema(description = OcppApiDocs.PUBLISH_SOLARFLUX + " It is `true` if left out.", example = "true")
	private boolean publishToSolarFlux = true;

	@Schema(description = OcppApiDocs.SOURCE_ID_TEMPLATE,
			example = "/ocpp/cp/{chargerIdentifier}/{connectorId}/{location}")
	@NotBlank
	@Size(max = 255)
	private @Nullable String sourceIdTemplate;

	/**
	 * Constructor.
	 */
	public OcppChargerSettingsInput() {
		super();
	}

	/**
	 * Create charger settings from this input.
	 *
	 * @return the new entity, never {@code null}
	 */
	public ChargePointSettings toEntity() {
		final var result = new ChargePointSettings(nonnull(chargePointId, "chargePointId"),
				nonnull(userId, "userId"), null);
		result.setPublishToSolarIn(publishToSolarIn);
		result.setPublishToSolarFlux(publishToSolarFlux);
		result.setSourceIdTemplate(sourceIdTemplate);
		return result;
	}

	/**
	 * Get the charge point ID.
	 *
	 * @return the charge point ID
	 */
	public final @Nullable Long getChargePointId() {
		return chargePointId;
	}

	/**
	 * Set the charge point ID.
	 *
	 * @param chargePointId
	 *        the charge point ID to set
	 */
	public final void setChargePointId(@Nullable Long chargePointId) {
		this.chargePointId = chargePointId;
	}

	/**
	 * Get the user ID.
	 *
	 * @return the user ID
	 */
	public final @Nullable Long getUserId() {
		return userId;
	}

	/**
	 * Set the user ID.
	 *
	 * @param userId
	 *        the user ID to set
	 */
	public final void setUserId(@Nullable Long userId) {
		this.userId = userId;
	}

	/**
	 * Get the publish to solar in.
	 *
	 * @return the publish to solar in
	 */
	public final boolean isPublishToSolarIn() {
		return publishToSolarIn;
	}

	/**
	 * Set the publish to solar in.
	 *
	 * @param publishToSolarIn
	 *        the publish to solar in to set
	 */
	public final void setPublishToSolarIn(boolean publishToSolarIn) {
		this.publishToSolarIn = publishToSolarIn;
	}

	/**
	 * Get the publish to solar flux.
	 *
	 * @return the publish to solar flux
	 */
	public final boolean isPublishToSolarFlux() {
		return publishToSolarFlux;
	}

	/**
	 * Set the publish to solar flux.
	 *
	 * @param publishToSolarFlux
	 *        the publish to solar flux to set
	 */
	public final void setPublishToSolarFlux(boolean publishToSolarFlux) {
		this.publishToSolarFlux = publishToSolarFlux;
	}

	/**
	 * Get the source ID template.
	 *
	 * @return the source ID template
	 */
	public final @Nullable String getSourceIdTemplate() {
		return sourceIdTemplate;
	}

	/**
	 * Set the source ID template.
	 *
	 * @param sourceIdTemplate
	 *        the source ID template to set
	 */
	public final void setSourceIdTemplate(@Nullable String sourceIdTemplate) {
		this.sourceIdTemplate = sourceIdTemplate;
	}

}
