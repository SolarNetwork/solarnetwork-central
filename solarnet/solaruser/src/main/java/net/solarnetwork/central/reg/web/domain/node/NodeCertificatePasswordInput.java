/* ==================================================================
 * NodeCertificatePasswordInput.java - 18/12/2026 4:14:52 pm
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
import net.solarnetwork.central.domain.Secret;

/**
 * The password of a node's certificate, from a form.
 *
 * @author matt
 * @version 1.1
 */
@SuppressWarnings("MultipleNullnessAnnotations")
@Schema(name = "NodeCertificatePasswordInput", description = "The password of a node's certificate.")
public class NodeCertificatePasswordInput {

	@Schema(description = "The password the node's certificate was created with.", format = "password",
			example = "Secret.123")
	@NotBlank
	@Secret
	private @Nullable String password;

	/**
	 * Constructor.
	 */
	public NodeCertificatePasswordInput() {
		super();
	}

	/**
	 * Get the password.
	 *
	 * @return the password
	 */
	public final @Nullable String getPassword() {
		return password;
	}

	/**
	 * Set the password.
	 *
	 * @param password
	 *        the password to set
	 */
	public final void setPassword(@Nullable String password) {
		this.password = password;
	}

}
