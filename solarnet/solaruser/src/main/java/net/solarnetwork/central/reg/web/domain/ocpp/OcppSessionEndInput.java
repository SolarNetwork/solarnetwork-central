/* ==================================================================
 * OcppSessionEndInput.java - 31/12/2026 5:09:00 pm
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

import java.util.UUID;
import org.jspecify.annotations.Nullable;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import net.solarnetwork.ocpp.domain.ChargeSessionEndReason;

/**
 * An OCPP charge session to end.
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("MultipleNullnessAnnotations")
@Schema(name = "OcppSessionEndInput", description = "An OCPP charge session to end.")
public class OcppSessionEndInput {

	@Schema(description = "The ID of the session to end.",
			example = "4372ced0-5555-4444-3333-fabe454cf141")
	@NotNull
	private @Nullable UUID id;

	@Schema(description = "The reason to save.", example = "Remote")
	@NotNull
	private @Nullable ChargeSessionEndReason endReason;

	@Schema(description = """
			The `token` of the authorization that ended the session, to save with it.""",
			example = "E10F2832")
	@Size(max = 20)
	private @Nullable String endAuthId;

	/**
	 * Constructor.
	 */
	public OcppSessionEndInput() {
		super();
	}

	/**
	 * Get the ID.
	 *
	 * @return the ID
	 */
	public final @Nullable UUID getId() {
		return id;
	}

	/**
	 * Set the ID.
	 *
	 * @param id
	 *        the ID to set
	 */
	public final void setId(@Nullable UUID id) {
		this.id = id;
	}

	/**
	 * Get the end reason.
	 *
	 * @return the end reason
	 */
	public final @Nullable ChargeSessionEndReason getEndReason() {
		return endReason;
	}

	/**
	 * Set the end reason.
	 *
	 * @param endReason
	 *        the end reason to set
	 */
	public final void setEndReason(@Nullable ChargeSessionEndReason endReason) {
		this.endReason = endReason;
	}

	/**
	 * Get the end auth ID.
	 *
	 * @return the end auth ID
	 */
	public final @Nullable String getEndAuthId() {
		return endAuthId;
	}

	/**
	 * Set the end auth ID.
	 *
	 * @param endAuthId
	 *        the end auth ID to set
	 */
	public final void setEndAuthId(@Nullable String endAuthId) {
		this.endAuthId = endAuthId;
	}

}
