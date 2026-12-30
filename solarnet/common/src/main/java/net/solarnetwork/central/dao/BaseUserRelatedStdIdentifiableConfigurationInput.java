/* ==================================================================
 * BaseUserRelatedStdIdentifiableConfigurationInput.java - 4/10/2024 1:26:19 pm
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

package net.solarnetwork.central.dao;

import java.util.Map;
import org.jspecify.annotations.Nullable;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import net.solarnetwork.central.domain.UserRelatedCompositeKey;

/**
 * Base DTO for user related identifiable configuration entities.
 *
 * @param <C>
 *        the configuration type
 * @param <K>
 *        the key type
 * @author matt
 * @version 1.1
 */
@SuppressWarnings("MultipleNullnessAnnotations")
public abstract class BaseUserRelatedStdIdentifiableConfigurationInput<C extends BaseIdentifiableUserModifiableEntity<C, K>, K extends UserRelatedCompositeKey<K>>
		extends BaseUserRelatedStdInput<C, K> {

	@Schema(description = "A display name.", example = "My configuration")
	@NotNull
	@NotBlank
	@Size(max = 64)
	private @Nullable String name;

	@Schema(description = """
			The service to use, as the `id` of one of the available services.""")
	@NotNull
	@NotBlank
	@Size(max = 128)
	private @Nullable String serviceIdentifier;

	@Schema(description = """
			The settings of the service, by their keys. The available services list the settings that
			each has.""")
	private @Nullable Map<String, Object> serviceProperties;

	/**
	 * Constructor.
	 */
	public BaseUserRelatedStdIdentifiableConfigurationInput() {
		super();
	}

	@SuppressWarnings("NullAway")
	@Override
	protected void populateConfiguration(C conf) {
		super.populateConfiguration(conf);
		conf.setName(name);
		conf.setServiceIdentifier(serviceIdentifier);
		conf.setServiceProps(serviceProperties);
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
	 * Get the identifier of the service to use.
	 *
	 * @return the identifier
	 */
	public final @Nullable String getServiceIdentifier() {
		return serviceIdentifier;
	}

	/**
	 * Set the identifier of the service to use.
	 *
	 * @param serviceIdentifier
	 *        the identifier to use
	 */
	public final void setServiceIdentifier(@Nullable String serviceIdentifier) {
		this.serviceIdentifier = serviceIdentifier;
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
