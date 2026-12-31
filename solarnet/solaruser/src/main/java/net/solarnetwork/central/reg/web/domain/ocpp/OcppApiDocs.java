/* ==================================================================
 * OcppApiDocs.java - 31/12/2026 5:50:00 pm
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

/**
 * OCPP API documentation constants.
 *
 * @author matt
 * @version 1.0
 */
public final class OcppApiDocs {

	private OcppApiDocs() {
		// not available
	}

	/** The description of the account ID of an input. */
	public static final String USER_ID_INPUT = """
			The ID of the account, which must be the one that makes the request.""";

	/** The description of the SolarIn flag. */
	public static final String PUBLISH_SOLARIN = "`true` to save charger datum in SolarNetwork.";

	/** The description of the SolarFlux flag. */
	public static final String PUBLISH_SOLARFLUX = "`true` to publish charger datum to SolarFlux.";

	/** The description of the source ID template, in Markdown. */
	public static final String SOURCE_ID_TEMPLATE = """
			The source ID to save charger datum with. It can have the parameters `{chargePointId}`,
			the ID of the charger; `{chargerIdentifier}`, its `info.id`; `{evseId}`; `{connectorId}`;
			and `{location}`, the location of the measurement.""";

	/** A note about authorizations that do not exist, in Markdown. */
	public static final String UNKNOWN_AUTHORIZATION_NOTE = """
			An authorization that does not exist, or belongs to another account, gets a `403`
			response.""";

	/** A note about chargers that do not exist, in Markdown. */
	public static final String UNKNOWN_CHARGER_NOTE = """
			A charger that does not exist, or belongs to another account, gets a `403` response.""";

	/**
	 * A note about changing chargers with a token that is limited to some
	 * nodes, in Markdown, to put after another note.
	 */
	public static final String CHARGER_POLICY_NOTE = """

			A charger of a node that the security policy of the token does not allow gets a `403`
			response.""";

	/** A note about charger settings that do not exist, in Markdown. */
	public static final String UNKNOWN_CHARGER_SETTINGS_NOTE = """
			A charger without settings, or that belongs to another account, gets a `403` response.""";

	/** A note about connectors that do not exist, in Markdown. */
	public static final String UNKNOWN_CONNECTOR_NOTE = """
			A connector that does not exist, or belongs to another account, gets a `403` response.""";

	/** A note about credentials that do not exist, in Markdown. */
	public static final String UNKNOWN_CREDENTIAL_NOTE = """
			Credentials that do not exist, or belong to another account, get a `403` response.""";

	/** A note about sessions that do not exist, in Markdown. */
	public static final String UNKNOWN_SESSION_NOTE = """
			A session that does not exist, or belongs to another account, gets a `403` response.""";

	/** A note about deleting what does not exist, in Markdown. */
	public static final String NOT_FOUND_NOTE = "If there is nothing to delete the response is a `404`.";

}
