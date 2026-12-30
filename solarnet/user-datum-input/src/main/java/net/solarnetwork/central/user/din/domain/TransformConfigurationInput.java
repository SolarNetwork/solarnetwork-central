/* ==================================================================
 * TransformConfigurationInput.java - 25/02/2024 7:42:20 am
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

package net.solarnetwork.central.user.din.domain;

import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.time.Instant;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import net.solarnetwork.central.din.domain.TransformConfiguration;
import net.solarnetwork.central.domain.UserLongCompositePK;

/**
 * DTO for datum input transform configuration.
 *
 * @author matt
 * @version 1.1
 */
@SuppressWarnings("MultipleNullnessAnnotations")
@Schema(name = "DatumInputTransformInput",
		description = "A conversion of posted data to datum, by a transform service.")
public class TransformConfigurationInput
		extends BaseDatumInputConfigurationInput<TransformConfiguration, UserLongCompositePK> {

	@Schema(description = "A name for the transform.", example = "Power meter JSON")
	@NotNull
	@NotBlank
	@Size(max = 64)
	private @Nullable String name;

	@Schema(description = """
			The transform service, as the `id` of one of the services of the list transform services
			method.""", example = "net.solarnetwork.central.din.XsltTransformService")
	@NotNull
	@NotBlank
	@Size(max = 128)
	private @Nullable String serviceIdentifier;

	@Schema(description = """
			The settings of the transform service, by their keys. The list transform services method
			gives the settings of each service. The XSLT service converts JSON and XML data, and has
			these:

			- `xslt`: the stylesheet, up to XSLT version 3
			- `cache-seconds`: how long to keep the compiled stylesheet, which rarely needs to be
			  set""", example = "{\"xslt\":\"<xsl:stylesheet version=...\"}")
	private @Nullable Map<String, Object> serviceProperties;

	/**
	 * Constructor.
	 */
	public TransformConfigurationInput() {
		super();
	}

	@SuppressWarnings("NullAway")
	@Override
	public TransformConfiguration toEntity(UserLongCompositePK id, Instant date) {
		TransformConfiguration conf = new TransformConfiguration(requireNonNullArgument(id, "id"), date,
				name, serviceIdentifier);
		populateConfiguration(conf);
		return conf;
	}

	@SuppressWarnings("NullAway")
	@Override
	protected void populateConfiguration(TransformConfiguration conf) {
		super.populateConfiguration(conf);
		conf.setName(name);
		conf.setServiceIdentifier(serviceIdentifier);
		conf.setServiceProps(serviceProperties);
	}

	/**
	 * Get the enabled flag.
	 *
	 * <p>
	 * Transforms can not be disabled, so this flag has no effect.
	 * </p>
	 *
	 * @return the enabled flag
	 */
	@Schema(hidden = true)
	@Override
	public boolean isEnabled() {
		return super.isEnabled();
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
	 * Get the identifier of the
	 * {@link net.solarnetwork.central.din.biz.TransformService} to use.
	 *
	 * @return the identifier
	 */
	public final @Nullable String getServiceIdentifier() {
		return serviceIdentifier;
	}

	/**
	 * Set the identifier of the
	 * {@link net.solarnetwork.central.din.biz.TransformService} to use.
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
