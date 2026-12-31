/* ==================================================================
 * OcppChargerInput.java - 31/12/2026 5:03:00 pm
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
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import net.solarnetwork.central.ocpp.domain.CentralChargePoint;
import net.solarnetwork.ocpp.domain.RegistrationStatus;

/**
 * An OCPP charger to create or update.
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("MultipleNullnessAnnotations")
@Schema(name = "OcppChargerInput", description = "An OCPP charger to create or update.")
public class OcppChargerInput {

	@Schema(description = "The ID of the charger to update. Leave it out to create one.", example = "2")
	private @Nullable Long id;

	@Schema(description = OcppApiDocs.USER_ID_INPUT, example = "123")
	@NotNull
	private @Nullable Long userId;

	@Schema(description = """
			The ID of the node that the datum of the charger are saved for. Any number of chargers can
			share a node.""", example = "101")
	@NotNull
	private @Nullable Long nodeId;

	@Schema(description = """
			`true` if the charger can be used for charge sessions. It is `false` if left out, also in
			an update.""", example = "true")
	private boolean enabled;

	@Schema(description = """
			The registration status. A charger must be `Accepted` to be used for charge sessions. It
			is `Pending` if left out, also in an update.""",
			requiredMode = Schema.RequiredMode.NOT_REQUIRED)
	@NotNull
	private RegistrationStatus registrationStatus = RegistrationStatus.Pending;

	@Schema(description = "The number of connectors of the charger.", example = "2")
	@Min(0)
	@Max(32767)
	private int connectorCount;

	@Schema(description = "Details of the charger.")
	@NotNull
	@Valid
	private OcppChargerInfoInput info = new OcppChargerInfoInput();

	/**
	 * Constructor.
	 */
	public OcppChargerInput() {
		super();
	}

	/**
	 * Create a charger from this input.
	 *
	 * @return the new entity, never {@code null}
	 */
	public CentralChargePoint toEntity() {
		final var result = new CentralChargePoint(id, nonnull(userId, "userId"),
				nonnull(nodeId, "nodeId"), (Instant) null);
		result.setEnabled(enabled);
		result.setRegistrationStatus(registrationStatus);
		result.setConnectorCount(connectorCount);
		info.populate(result.getInfo());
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
	 * Get the node ID.
	 *
	 * @return the node ID
	 */
	public final @Nullable Long getNodeId() {
		return nodeId;
	}

	/**
	 * Set the node ID.
	 *
	 * @param nodeId
	 *        the node ID to set
	 */
	public final void setNodeId(@Nullable Long nodeId) {
		this.nodeId = nodeId;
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
	 * Get the registration status.
	 *
	 * @return the registration status
	 */
	public final RegistrationStatus getRegistrationStatus() {
		return registrationStatus;
	}

	/**
	 * Set the registration status.
	 *
	 * @param registrationStatus
	 *        the registration status to set
	 */
	public final void setRegistrationStatus(RegistrationStatus registrationStatus) {
		this.registrationStatus = registrationStatus;
	}

	/**
	 * Get the connector count.
	 *
	 * @return the connector count
	 */
	public final int getConnectorCount() {
		return connectorCount;
	}

	/**
	 * Set the connector count.
	 *
	 * @param connectorCount
	 *        the connector count to set
	 */
	public final void setConnectorCount(int connectorCount) {
		this.connectorCount = connectorCount;
	}

	/**
	 * Get the info.
	 *
	 * @return the info
	 */
	public final OcppChargerInfoInput getInfo() {
		return info;
	}

	/**
	 * Set the info.
	 *
	 * @param info
	 *        the info to set
	 */
	public final void setInfo(OcppChargerInfoInput info) {
		this.info = info;
	}

}
