/* ==================================================================
 * OscpApiDocs.java - 1/01/2027 11:30:00 am
 *
 * Copyright 2027 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.reg.web.domain.oscp;

/**
 * OSCP API documentation constants.
 *
 * @author matt
 * @version 1.0
 */
public final class OscpApiDocs {

	private OscpApiDocs() {
		// not available
	}

	/** A note about capacity providers that do not exist, in Markdown. */
	public static final String UNKNOWN_PROVIDER_NOTE = """
			A capacity provider that does not exist, or belongs to another account, gets a `403`
			response.""";

	/** A note about capacity optimizers that do not exist, in Markdown. */
	public static final String UNKNOWN_OPTIMIZER_NOTE = """
			A capacity optimizer that does not exist, or belongs to another account, gets a `403`
			response.""";

	/** A note about capacity groups that do not exist, in Markdown. */
	public static final String UNKNOWN_GROUP_NOTE = """
			A capacity group that does not exist, or belongs to another account, gets a `403` response.""";

	/** A note about capacity group settings that do not exist, in Markdown. */
	public static final String UNKNOWN_GROUP_SETTINGS_NOTE = """
			A capacity group without settings, or that belongs to another account, gets a `403`
			response.""";

	/** A note about assets that do not exist, in Markdown. */
	public static final String UNKNOWN_ASSET_NOTE = """
			An asset that does not exist, or belongs to another account, gets a `403` response.""";

	/** A note about deleting what does not exist, in Markdown. */
	public static final String DELETE_UNKNOWN_NOTE = "What does not exist is ignored.";

	/** A note about creating a system, in Markdown. */
	public static final String CREATE_SYSTEM_NOTE = """
			The response has a `token`, for the system to authenticate with in SolarNetwork. It is not
			given again, so save it. A `baseUrl` that another system of this kind in the account has
			gets a `422` response, with the code `DAO.00101`.""";

	/** A note about updating a system, in Markdown. */
	public static final String UPDATE_SYSTEM_NOTE = """
			Without a `baseUrl`, `oscpVersion`, or `registrationStatus` the saved value is kept, as a
			system can set these when it registers with SolarNetwork. All other properties are replaced.

			Without an `oauth-client-secret` the saved secret is kept, and `null` removes it. If the
			`baseUrl` or `oauth-token-url` of a system that uses OAuth is changed, or OAuth is added, the
			secret must be given in the same request, or as `null`. Otherwise the response is a `422`, and
			nothing is changed. That way a secret is not sent to another server without the client knowing
			it.

			If the `baseUrl` is changed, the token that the system gave when it registered with
			SolarNetwork is removed, too. So unless it uses OAuth, the system must register again. The
			same URL as the saved one is not a change.""";

	/** A note about the node of an asset or settings, in Markdown. */
	public static final String NODE_NOTE = """
			The account must own the node, and the security policy of the token must allow it: otherwise
			the response is a `403`.""";

}
