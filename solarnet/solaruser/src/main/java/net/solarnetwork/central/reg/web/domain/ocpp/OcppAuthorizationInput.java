/* ==================================================================
 * OcppAuthorizationInput.java - 31/12/2026 5:01:00 pm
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

package net.solarnetwork.central.reg.web.domain.ocpp;

import static net.solarnetwork.util.ObjectUtils.nonnull;
import java.time.Instant;
import org.jspecify.annotations.Nullable;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import net.solarnetwork.central.ocpp.domain.CentralAuthorization;

/**
 * An OCPP authorization to create or update.
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("MultipleNullnessAnnotations")
@Schema(name = "OcppAuthorizationInput", description = "An OCPP authorization to create or update.")
public class OcppAuthorizationInput {

	@Schema(description = """
			The ID of the authorization to update. Leave it out to create one.""", example = "4")
	private @Nullable Long id;

	@Schema(description = OcppApiDocs.USER_ID_INPUT, example = "123")
	@NotNull
	private @Nullable Long userId;

	@Schema(description = """
			The identifier that is presented to a charger, such as that of an RFID card. It must be
			unique within the account. The value `vid:*` matches all identifiers that start with
			`vid:`, in upper or lower case, which some chargers send for the ID of a vehicle.""",
			example = "E10F2832")
	@NotBlank
	@Size(max = 20)
	private @Nullable String token;

	@Schema(description = """
			`true` if the authorization can be used for charge sessions. It is `false` if left out.""",
			example = "true")
	private boolean enabled;

	@Schema(description = """
			A date from which the authorization can not be used, such as `2030-01-01 00:00:00Z` or
			`2030-01-01T00:00:00Z`. If left out, the authorization does not expire.""",
			example = "2030-01-01 00:00:00Z", implementation = String.class)
	private @Nullable Instant expiryDate;

	@Schema(description = """
			An optional identifier of a group that the authorization belongs to. Chargers get it as
			the `parentIdTag` of OCPP 1.6, or the `groupIdToken` of OCPP 2.""", example = "FLEET-1")
	@Size(max = 20)
	private @Nullable String parentId;

	/**
	 * Constructor.
	 */
	public OcppAuthorizationInput() {
		super();
	}

	/**
	 * Create an authorization from this input.
	 *
	 * @return the new entity, never {@code null}
	 */
	public CentralAuthorization toEntity() {
		final var result = new CentralAuthorization(id, nonnull(userId, "userId"), null);
		result.setToken(token);
		result.setEnabled(enabled);
		result.setExpiryDate(expiryDate);
		result.setParentId(parentId);
		return result;
	}

	/**
	 * Get the ID.
	 *
	 * @return the ID
	 */
	public final @Nullable Long getId() {
		return id;
	}

	/**
	 * Set the ID.
	 *
	 * @param id
	 *        the ID to set
	 */
	public final void setId(@Nullable Long id) {
		this.id = id;
	}

	/**
	 * Get the user ID.
	 *
	 * @return the user ID
	 */
	public final @Nullable Long getUserId() {
		return userId;
	}

	/**
	 * Set the user ID.
	 *
	 * @param userId
	 *        the user ID to set
	 */
	public final void setUserId(@Nullable Long userId) {
		this.userId = userId;
	}

	/**
	 * Get the token.
	 *
	 * @return the token
	 */
	public final @Nullable String getToken() {
		return token;
	}

	/**
	 * Set the token.
	 *
	 * @param token
	 *        the token to set
	 */
	public final void setToken(@Nullable String token) {
		this.token = token;
	}

	/**
	 * Get the enabled.
	 *
	 * @return the enabled
	 */
	public final boolean isEnabled() {
		return enabled;
	}

	/**
	 * Set the enabled.
	 *
	 * @param enabled
	 *        the enabled to set
	 */
	public final void setEnabled(boolean enabled) {
		this.enabled = enabled;
	}

	/**
	 * Get the expiry date.
	 *
	 * @return the expiry date
	 */
	public final @Nullable Instant getExpiryDate() {
		return expiryDate;
	}

	/**
	 * Set the expiry date.
	 *
	 * @param expiryDate
	 *        the expiry date to set
	 */
	public final void setExpiryDate(@Nullable Instant expiryDate) {
		this.expiryDate = expiryDate;
	}

	/**
	 * Get the parent ID.
	 *
	 * @return the parent ID
	 */
	public final @Nullable String getParentId() {
		return parentId;
	}

	/**
	 * Set the parent ID.
	 *
	 * @param parentId
	 *        the parent ID to set
	 */
	public final void setParentId(@Nullable String parentId) {
		this.parentId = parentId;
	}

}
