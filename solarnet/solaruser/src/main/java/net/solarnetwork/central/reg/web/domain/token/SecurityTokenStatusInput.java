/* ==================================================================
 * SecurityTokenStatusInput.java - 18/12/2026 12:07:41 pm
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
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import net.solarnetwork.central.security.SecurityTokenStatus;

/**
 * A security token status to set, from a form.
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("MultipleNullnessAnnotations")
@Schema(name = "SecurityTokenStatusInput", description = "A security token status to set.")
public class SecurityTokenStatusInput {

	@Schema(description = "The ID of the token to update.", example = "5Bt7IkWw42jw_peVVrbR")
	@NotBlank
	@Size(max = 20)
	private @Nullable String tokenId;

	@Schema(description = "The status to set. A `Disabled` token cannot be used until it is made "
			+ "`Active` again.")
	@NotNull
	private @Nullable SecurityTokenStatus status;

	/**
	 * Constructor.
	 */
	public SecurityTokenStatusInput() {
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
	 * Get the status.
	 *
	 * @return the status
	 */
	public final @Nullable SecurityTokenStatus getStatus() {
		return status;
	}

	/**
	 * Set the status.
	 *
	 * @param status
	 *        the status to set
	 */
	public final void setStatus(@Nullable SecurityTokenStatus status) {
		this.status = status;
	}

}
