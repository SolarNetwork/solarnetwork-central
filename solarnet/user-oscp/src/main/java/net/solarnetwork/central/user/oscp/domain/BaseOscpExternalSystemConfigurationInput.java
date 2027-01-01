/* ==================================================================
 * BaseOscpExternalSystemConfigurationInput.java - 15/08/2022 1:09:08 pm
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

import java.net.URI;
import org.jspecify.annotations.Nullable;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import net.solarnetwork.central.oscp.domain.BaseOscpExternalSystemConfiguration;
import net.solarnetwork.central.oscp.domain.RegistrationStatus;

/**
 * Base DTO for external system configuration input.
 *
 * @param <T>
 *        the configuration type
 * @author matt
 * @version 1.1
 */
@SuppressWarnings("MultipleNullnessAnnotations")
public abstract class BaseOscpExternalSystemConfigurationInput<T extends BaseOscpExternalSystemConfiguration<T>>
		extends BaseOscpConfigurationInput<T> {

	/**
	 * A regular expression for an {@code http} or {@code https} URL with a
	 * host.
	 *
	 * @since 1.1
	 */
	public static final String HTTP_URL_REGEX = "[Hh][Tt][Tt][Pp][Ss]?://[^/?#]+.*";

	@Schema(description = """
			The `http` or `https` URL of the OSCP API of the system, which the paths of the messages
			are added to. It must be unique among the systems of this kind in the account. A system that registers
			with SolarNetwork replaces it with the URL that it gives, so it can be left out for such a
			system. An update without it keeps the saved one.""",
			example = "https://oscp.example.com/oscp/2.0")
	@Size(max = 256)
	@Pattern(regexp = HTTP_URL_REGEX)
	private @Nullable String baseUrl;

	@Schema(description = """
			The OSCP version that the system uses. SolarNetwork supports `2.0`, and sends no messages
			to a system without it. A system that registers with SolarNetwork sets it, so it can be
			left out for such a system. An update without it keeps the saved one.""", example = "2.0")
	@Size(max = 8)
	private @Nullable String oscpVersion;

	@Schema(description = """
			The registration status. If left out, a new system is `Pending`, and an update keeps the
			status. When the system registers with SolarNetwork, the status changes to `Registered`,
			or to `Failed` if SolarNetwork can not register with the system in return. Only a
			`Registered` system gets messages, so set that for a system that does not register.""",
			example = "Pending")
	private @Nullable RegistrationStatus registrationStatus;

	@SuppressWarnings("NullAway")
	@Override
	protected void populateConfiguration(T conf) {
		super.populateConfiguration(conf);
		conf.setBaseUrl(baseUrl);
		conf.setOscpVersion(oscpVersion);
		conf.setRegistrationStatus(registrationStatus());
	}

	/**
	 * Get the base URL to the OSCP API.
	 *
	 * @return the baseUrl the base URL
	 */
	public final @Nullable String getBaseUrl() {
		return baseUrl;
	}

	/**
	 * Set the base URL to the OSCP API.
	 *
	 * @param baseUrl
	 *        the URL to set, as a {@link URI} so that text in another form is
	 *        refused
	 */
	public final void setBaseUrl(@Nullable URI baseUrl) {
		this.baseUrl = (baseUrl != null ? baseUrl.toString() : null);
	}

	/**
	 * Get the OSCP version.
	 *
	 * @return the version
	 */
	public final @Nullable String getOscpVersion() {
		return oscpVersion;
	}

	/**
	 * Set the OSCP version.
	 *
	 * @param oscpVersion
	 *        the version to set
	 */
	public final void setOscpVersion(@Nullable String oscpVersion) {
		this.oscpVersion = oscpVersion;
	}

	/**
	 * Get the registration status to use for a new system.
	 *
	 * @return the registration status, or {@code Pending} if none is configured
	 * @since 1.1
	 */
	protected final RegistrationStatus registrationStatus() {
		return (registrationStatus != null ? registrationStatus : RegistrationStatus.Pending);
	}

	/**
	 * Get the registration status.
	 *
	 * @return the registrationStatus, or {@code null} to use {@code Pending} in
	 *         a new system and to keep the existing one in an update
	 */
	public final @Nullable RegistrationStatus getRegistrationStatus() {
		return registrationStatus;
	}

	/**
	 * Set the registration status.
	 *
	 * @param registrationStatus
	 *        the registrationStatus to set
	 */
	public final void setRegistrationStatus(@Nullable RegistrationStatus registrationStatus) {
		this.registrationStatus = registrationStatus;
	}

}
