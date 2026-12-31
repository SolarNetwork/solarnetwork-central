/* ==================================================================
 * OcppConnectorInput.java - 31/12/2026 5:07:00 pm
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
import org.jspecify.annotations.Nullable;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import net.solarnetwork.central.ocpp.domain.CentralChargePointConnector;

/**
 * An OCPP connector to create or update.
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("MultipleNullnessAnnotations")
@Schema(name = "OcppConnectorInput", description = "An OCPP connector to create or update.")
public class OcppConnectorInput {

	@Schema(description = "The ID of the charger that the connector belongs to.", example = "2")
	@NotNull
	private @Nullable Long chargePointId;

	@Schema(description = """
			The ID of the EVSE that the connector belongs to, for OCPP 2. It is `0` if left out, as it
			is for OCPP 1.6.""", example = "0")
	@Min(0)
	private int evseId;

	@Schema(description = """
			The number of the connector. The first one of a charger is `1`. The number `0` stands for
			the charger as a whole.""", example = "1")
	@NotNull
	@Min(0)
	private @Nullable Integer connectorId;

	@Schema(description = OcppApiDocs.USER_ID_INPUT, example = "123")
	@NotNull
	private @Nullable Long userId;

	@Schema(description = "The state of the connector.")
	@NotNull
	@Valid
	private @Nullable OcppConnectorInfoInput info;

	/**
	 * Constructor.
	 */
	public OcppConnectorInput() {
		super();
	}

	/**
	 * Create a connector from this input.
	 *
	 * @return the new entity, never {@code null}
	 */
	public CentralChargePointConnector toEntity() {
		final var result = new CentralChargePointConnector(nonnull(chargePointId, "chargePointId"),
				evseId, nonnull(connectorId, "connectorId"), nonnull(userId, "userId"), null);
		result.setInfo(nonnull(info, "info").toStatusNotification());
		return result;
	}

	/**
	 * Get the charge point ID.
	 *
	 * @return the charge point ID
	 */
	public final @Nullable Long getChargePointId() {
		return chargePointId;
	}

	/**
	 * Set the charge point ID.
	 *
	 * @param chargePointId
	 *        the charge point ID to set
	 */
	public final void setChargePointId(@Nullable Long chargePointId) {
		this.chargePointId = chargePointId;
	}

	/**
	 * Get the EVSE ID.
	 *
	 * @return the EVSE ID
	 */
	public final int getEvseId() {
		return evseId;
	}

	/**
	 * Set the EVSE ID.
	 *
	 * @param evseId
	 *        the EVSE ID to set
	 */
	public final void setEvseId(int evseId) {
		this.evseId = evseId;
	}

	/**
	 * Get the connector ID.
	 *
	 * @return the connector ID
	 */
	public final @Nullable Integer getConnectorId() {
		return connectorId;
	}

	/**
	 * Set the connector ID.
	 *
	 * @param connectorId
	 *        the connector ID to set
	 */
	public final void setConnectorId(@Nullable Integer connectorId) {
		this.connectorId = connectorId;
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
	 * Get the info.
	 *
	 * @return the info
	 */
	public final @Nullable OcppConnectorInfoInput getInfo() {
		return info;
	}

	/**
	 * Set the info.
	 *
	 * @param info
	 *        the info to set
	 */
	public final void setInfo(@Nullable OcppConnectorInfoInput info) {
		this.info = info;
	}

}
