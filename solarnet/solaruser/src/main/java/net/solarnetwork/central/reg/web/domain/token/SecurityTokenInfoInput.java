/* ==================================================================
 * SecurityTokenInfoInput.java - 18/12/2026 12:05:14 pm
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

package net.solarnetwork.central.reg.web.domain.token;

import org.jspecify.annotations.Nullable;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Security token information to update, from a form.
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("MultipleNullnessAnnotations")
@Schema(name = "SecurityTokenInfoInput", description = "Security token information to update.")
public class SecurityTokenInfoInput {

	@Schema(description = "The ID of the token to update.", example = "5Bt7IkWw42jw_peVVrbR")
	@NotBlank
	@Size(max = 20)
	private @Nullable String tokenId;

	@Schema(description = "The name to set. If not given, or blank, the token's name is removed.",
			example = "Dashboard")
	@Size(max = 128)
	private @Nullable String name;

	@Schema(description = """
			The description to set. If not given, or blank, the token's description is
			removed.""", example = "Read-only access for the office dashboard.")
	@Size(max = 512)
	private @Nullable String description;

	/**
	 * Constructor.
	 */
	public SecurityTokenInfoInput() {
		super();
	}

	/**
	 * Get the token ID.
	 *
	 * @return the token ID
	 */
	public final @Nullable String getTokenId() {
		return tokenId;
	}

	/**
	 * Set the token ID.
	 *
	 * @param tokenId
	 *        the token ID to set
	 */
	public final void setTokenId(@Nullable String tokenId) {
		this.tokenId = tokenId;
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
	 * Get the description.
	 *
	 * @return the description
	 */
	public final @Nullable String getDescription() {
		return description;
	}

	/**
	 * Set the description.
	 *
	 * @param description
	 *        the description to set
	 */
	public final void setDescription(@Nullable String description) {
		this.description = description;
	}

}
