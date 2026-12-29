/* ==================================================================
 * NodeCreateInput.java - 18/12/2026 4:13:20 pm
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

package net.solarnetwork.central.reg.web.domain.node;

import org.jspecify.annotations.Nullable;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import net.solarnetwork.central.domain.Secret;
import net.solarnetwork.central.domain.validation.ValidCountryCode;
import net.solarnetwork.central.domain.validation.ValidTimeZoneId;

/**
 * The details of a node to create with a certificate, from a form.
 *
 * @author matt
 * @version 1.2
 */
@SuppressWarnings("MultipleNullnessAnnotations")
@Schema(name = "NodeCreateInput", description = "The details of a node to create with a certificate.")
public class NodeCreateInput {

	@Schema(description = """
			The time zone of the node's location, as an IANA time zone region identifier; an offset
			such as `+12:00` is not accepted.""", example = "Pacific/Auckland")
	@NotBlank
	@Size(max = 64)
	@ValidTimeZoneId(region = true)
	private @Nullable String timeZone;

	@Schema(description = "The 2-letter ISO 3166 country code of the node's location.", example = "NZ")
	@NotBlank
	@Size(min = 2, max = 2)
	@ValidCountryCode
	private @Nullable String country;

	@Schema(description = """
			A password to encrypt the node's private key and certificate with. SolarNetwork does
			not keep it: it is needed to download or renew the certificate.""", format = "password",
			example = "Secret.123")
	@NotBlank
	@Secret
	private @Nullable String keystorePassword;

	/**
	 * Constructor.
	 */
	public NodeCreateInput() {
		super();
	}

	/**
	 * Get the time zone ID.
	 *
	 * @return the time zone ID
	 */
	public final @Nullable String getTimeZone() {
		return timeZone;
	}

	/**
	 * Set the time zone ID.
	 *
	 * @param timeZone
	 *        the time zone ID to set
	 */
	public final void setTimeZone(@Nullable String timeZone) {
		this.timeZone = timeZone;
	}

	/**
	 * Get the country code.
	 *
	 * @return the country code
	 */
	public final @Nullable String getCountry() {
		return country;
	}

	/**
	 * Set the country code.
	 *
	 * @param country
	 *        the country code to set
	 */
	public final void setCountry(@Nullable String country) {
		this.country = country;
	}

	/**
	 * Get the keystore password.
	 *
	 * @return the keystore password
	 */
	public final @Nullable String getKeystorePassword() {
		return keystorePassword;
	}

	/**
	 * Set the keystore password.
	 *
	 * @param keystorePassword
	 *        the keystore password to set
	 */
	public final void setKeystorePassword(@Nullable String keystorePassword) {
		this.keystorePassword = keystorePassword;
	}

}
