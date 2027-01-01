/* ==================================================================
 * ServerAuthConfigurationInput.java - 8/08/2023 5:48:28 am
 *
 * Copyright 2023 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.user.dnp3.domain;

import java.time.Instant;
import org.jspecify.annotations.Nullable;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import net.solarnetwork.central.dnp3.domain.ServerAuthConfiguration;
import net.solarnetwork.central.domain.UserLongStringCompositePK;

/**
 * DTO for DNP3 server auth configuration.
 *
 * @author matt
 * @version 1.1
 */
@SuppressWarnings("MultipleNullnessAnnotations")
@Schema(name = "Dnp3ServerAuthorizationInput",
		description = "A server authorization to save, which its `identifier` identifies.")
public class ServerAuthConfigurationInput
		extends BaseDnp3ConfigurationInput<ServerAuthConfiguration, UserLongStringCompositePK> {

	@Schema(description = """
			The subject distinguished name of the client certificate that can connect. It is saved in
			RFC 2253 form, without spaces after the commas. The parts must be in the order of that form,
			as `openssl x509 -noout -subject -nameopt RFC2253` shows them after `subject=`. The letter
			case of the values must be that of the certificate, too. Text that is not a distinguished name
			gets a `422` response.""",
			example = "CN=example.com,C=NZ")
	@NotNull
	@NotBlank
	@Size(max = 512)
	private @Nullable String identifier;

	@Schema(description = "A name, for display.", example = "Test Server Auth")
	@NotNull
	@NotBlank
	@Size(max = 64)
	private @Nullable String name;

	@SuppressWarnings("NullAway")
	@Override
	public ServerAuthConfiguration toEntity(UserLongStringCompositePK id, Instant date) {
		ServerAuthConfiguration conf = new ServerAuthConfiguration(id, date, name);
		populateConfiguration(conf);
		return conf;
	}

	@SuppressWarnings("NullAway")
	@Override
	protected void populateConfiguration(ServerAuthConfiguration conf) {
		super.populateConfiguration(conf);
		conf.setName(name);
	}

	/**
	 * Get the identifier.
	 *
	 * @return the identifier
	 */
	public final @Nullable String getIdentifier() {
		return identifier;
	}

	/**
	 * Set the identifier.
	 *
	 * @param identifier
	 *        the identifier to set
	 */
	public final void setIdentifier(@Nullable String identifier) {
		this.identifier = identifier;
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
	 * Set the name
	 *
	 * @param name
	 *        the name to set
	 */
	public final void setName(@Nullable String name) {
		this.name = name;
	}

}
