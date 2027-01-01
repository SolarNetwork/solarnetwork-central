/* ==================================================================
 * CapacityGroupSettingsInput.java - 11/10/2022 5:50:27 pm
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

import java.time.Instant;
import org.jspecify.annotations.Nullable;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.oscp.domain.CapacityGroupSettings;

/**
 * DTO for capacity group settings.
 *
 * @author matt
 * @version 1.1
 */
@SuppressWarnings("MultipleNullnessAnnotations")
@Schema(name = "OscpCapacityGroupSettingsInput",
		description = "OSCP settings to save for one capacity group.")
public class CapacityGroupSettingsInput
		implements OscpConfigurationInput<CapacityGroupSettings, UserLongCompositePK> {

	@Schema(description = "`true` to save OSCP datum in SolarNetwork. It is `true` if left out.",
			example = "true")
	private boolean publishToSolarIn = true;
	@Schema(description = "`true` to publish OSCP datum to SolarFlux. It is `true` if left out.",
			example = "true")
	private boolean publishToSolarFlux = true;
	@Schema(description = """
			The source ID to save OSCP datum with. It can have parameters such as `{role}`,
			`{action}`, `{cp}`, `{co}`, and `{cgIdentifier}`. If left out, or empty,
			that of the account is used.""", example = "/oscp/{role}/{action}/{cp}/{co}/{cgIdentifier}")
	@Size(max = 255)
	private @Nullable String sourceIdTemplate;

	@Schema(description = """
			The ID of the node to save OSCP datum for. The account must own the node.""",
			example = "101")
	@NotNull
	private @Nullable Long nodeId;

	@Override
	public CapacityGroupSettings toEntity(UserLongCompositePK id) {
		CapacityGroupSettings conf = new CapacityGroupSettings(id.getUserId(), id.getEntityId(),
				Instant.now());
		populateConfiguration(conf);
		return conf;
	}

	private void populateConfiguration(CapacityGroupSettings conf) {
		conf.setPublishToSolarIn(publishToSolarIn);
		conf.setPublishToSolarFlux(publishToSolarFlux);
		// an empty template is the same as none
		conf.setSourceIdTemplate(
				sourceIdTemplate != null && !sourceIdTemplate.isBlank() ? sourceIdTemplate : null);
		conf.setNodeId(nodeId);
	}

	/**
	 * Get the "publish to SolarIn" toggle.
	 *
	 * @return {@literal true} if data from this group should be published to
	 *         SolarIn
	 */
	public final boolean isPublishToSolarIn() {
		return publishToSolarIn;
	}

	/**
	 * Set the "publish to SolarIn" toggle.
	 *
	 * @param publishToSolarIn
	 *        {@literal true} if data from this group should be published to
	 *        SolarIn
	 */
	public final void setPublishToSolarIn(boolean publishToSolarIn) {
		this.publishToSolarIn = publishToSolarIn;
	}

	/**
	 * Get the "publish to SolarFlux" toggle.
	 *
	 * @return {@literal true} if data from this group should be published to
	 *         SolarFlux
	 */
	public final boolean isPublishToSolarFlux() {
		return publishToSolarFlux;
	}

	/**
	 * Set the "publish to SolarFlux" toggle.
	 *
	 * @param publishToSolarFlux
	 *        {@literal true} if data from this group should be published to
	 *        SolarFlux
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
	 *        the template to set
	 */
	public final void setSourceIdTemplate(@Nullable String sourceIdTemplate) {
		this.sourceIdTemplate = sourceIdTemplate;
	}

	/**
	 * Get the node ID.
	 *
	 * @return the node ID
	 */
	public final @Nullable Long getNodeId() {
		return nodeId;
	}

	/**
	 * Set the node ID.
	 *
	 * @param nodeId
	 *        the node ID to set
	 */
	public final void setNodeId(@Nullable Long nodeId) {
		this.nodeId = nodeId;
	}

}
