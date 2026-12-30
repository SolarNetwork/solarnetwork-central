/* ==================================================================
 * CloudDatumStreamMappingConfigurationInput.java - 16/10/2024 10:35:51 am
 *
 * Copyright 2024 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.user.c2c.domain;

import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.time.Instant;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamMappingConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamMappingRelated;
import net.solarnetwork.central.c2c.domain.CloudIntegrationConfiguration;
import net.solarnetwork.central.dao.BaseUserRelatedStdInput;
import net.solarnetwork.central.domain.UserLongCompositePK;

/**
 * DTO for cloud datum stream mapping configuration.
 *
 * <p>
 * Mappings can not be disabled, so an {@code enabled} JSON property has no
 * effect and is ignored.
 * </p>
 *
 * @author matt
 * @version 1.2
 */
@Schema(name = "CloudDatumStreamMappingInput",
		description = "A group of mappings of cloud data values to datum properties to save.")
@SuppressWarnings("MultipleNullnessAnnotations")
@JsonIgnoreProperties("enabled")
public class CloudDatumStreamMappingConfigurationInput extends
		BaseUserRelatedStdInput<CloudDatumStreamMappingConfiguration, UserLongCompositePK> implements
		CloudIntegrationsConfigurationInput<CloudDatumStreamMappingConfiguration, UserLongCompositePK>,
		CloudDatumStreamMappingRelated {

	@Schema(description = "A display name.", example = "Site 1 inverters")
	@NotNull
	@NotBlank
	@Size(max = 64)
	private @Nullable String name;

	@Schema(description = "The ID of the cloud integration to use.", example = "1")
	@NotNull
	private @Nullable Long integrationId;

	@Schema(description = "Any extra details to save with the mapping. SolarNetwork does not use them.",
			example = "{\"note\":\"For site 1\"}")
	private @Nullable Map<String, Object> serviceProperties;

	/**
	 * Constructor.
	 */
	public CloudDatumStreamMappingConfigurationInput() {
		super();
	}

	@SuppressWarnings("NullAway")
	@Override
	public CloudDatumStreamMappingConfiguration toEntity(UserLongCompositePK id, Instant date) {
		CloudDatumStreamMappingConfiguration conf = new CloudDatumStreamMappingConfiguration(
				requireNonNullArgument(id, "id"), date, name, integrationId);
		populateConfiguration(conf);
		return conf;
	}

	@SuppressWarnings("NullAway")
	@Override
	protected void populateConfiguration(CloudDatumStreamMappingConfiguration conf) {
		super.populateConfiguration(conf);
		conf.setName(name);
		conf.setIntegrationId(integrationId);
		conf.setServiceProps(serviceProperties);
	}

	/**
	 * Get the associated {@link CloudIntegrationConfiguration}
	 * {@code configId}.
	 *
	 * @return the integration ID
	 */
	public final @Nullable Long getIntegrationId() {
		return integrationId;
	}

	/**
	 * Set the associated {@link CloudIntegrationConfiguration}
	 * {@code configId}.
	 *
	 * @param integrationId
	 *        the datum integration ID to set
	 */
	public final void setIntegrationId(@Nullable Long integrationId) {
		this.integrationId = integrationId;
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
	 * Get the service properties.
	 *
	 * @return the service properties
	 */
	public final @Nullable Map<String, Object> getServiceProperties() {
		return serviceProperties;
	}

	/**
	 * Set the service properties to use.
	 *
	 * @param serviceProperties
	 *        the service properties to set
	 */
	public final void setServiceProperties(@Nullable Map<String, Object> serviceProperties) {
		this.serviceProperties = serviceProperties;
	}

}
