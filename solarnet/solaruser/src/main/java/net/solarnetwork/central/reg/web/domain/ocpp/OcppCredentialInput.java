/* ==================================================================
 * OcppCredentialInput.java - 31/12/2026 5:08:00 pm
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
import java.util.LinkedHashSet;
import java.util.List;
import org.jspecify.annotations.Nullable;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import net.solarnetwork.central.domain.Secret;
import net.solarnetwork.central.ocpp.domain.CentralSystemUser;

/**
 * OCPP credentials to create or update.
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("MultipleNullnessAnnotations")
@Schema(name = "OcppCredentialInput", description = "OCPP credentials to create or update.")
public class OcppCredentialInput {

	@Schema(description = """
			The ID of the credentials to update. Leave it out to create them.""", example = "8")
	private @Nullable Long id;

	@Schema(description = OcppApiDocs.USER_ID_INPUT, example = "123")
	@NotNull
	private @Nullable Long userId;

	@Schema(description = """
			The username, which must be unique among **all** accounts of SolarNetwork.""",
			example = "supercharger123")
	@NotBlank
	@Size(max = 64)
	private @Nullable String username;

	@Schema(description = """
			The password, of 72 bytes at most. If it is left out or empty, new credentials get a
			generated password, which is in the response, and existing ones keep the password they
			have.""", example = "Secret.123", format = "password")
	@Size(max = 72)
	@Secret
	private @Nullable String password;

	@Schema(description = """
			The `info.id` identifiers of the chargers that can connect with the credentials. If left
			out, also in an update, any charger of the account can.""", example = "[\"CP0001\"]")
	private @Nullable List<@Size(max = 48) String> allowedChargePoints;

	/**
	 * Constructor.
	 */
	public OcppCredentialInput() {
		super();
	}

	/**
	 * Create credentials from this input.
	 *
	 * @return the new entity, never {@code null}
	 */
	public CentralSystemUser toEntity() {
		final var result = new CentralSystemUser(id, nonnull(userId, "userId"), null);
		result.setUsername(username);
		result.setPassword(password);
		result.setAllowedChargePoints(
				allowedChargePoints != null ? new LinkedHashSet<>(allowedChargePoints) : null);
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
	 * Get the username.
	 *
	 * @return the username
	 */
	public final @Nullable String getUsername() {
		return username;
	}

	/**
	 * Set the username.
	 *
	 * @param username
	 *        the username to set
	 */
	public final void setUsername(@Nullable String username) {
		this.username = username;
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
	 *        the password to set, or {@code null} to generate one for new
	 *        credentials or keep the existing one; an empty value will be
	 *        normalized to {@code null}
	 */
	public final void setPassword(@Nullable String password) {
		this.password = (password != null && password.isEmpty() ? null : password);
	}

	/**
	 * Get the allowed charge points.
	 *
	 * @return the allowed charge points
	 */
	public final @Nullable List<@Size(max = 48) String> getAllowedChargePoints() {
		return allowedChargePoints;
	}

	/**
	 * Set the allowed charge points.
	 *
	 * @param allowedChargePoints
	 *        the allowed charge points to set
	 */
	public final void setAllowedChargePoints(
			@Nullable List<@Size(max = 48) String> allowedChargePoints) {
		this.allowedChargePoints = allowedChargePoints;
	}

}
