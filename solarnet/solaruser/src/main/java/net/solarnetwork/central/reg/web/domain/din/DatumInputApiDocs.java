/* ==================================================================
 * DatumInputApiDocs.java - 30/12/2026 1:30:00 pm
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

package net.solarnetwork.central.reg.web.domain.din;

import net.solarnetwork.central.reg.web.domain.UserApiDocs;

/**
 * Datum input API documentation text and links.
 *
 * <p>
 * These constants can be used in OpenAPI annotations, so wording shared by many
 * API methods is written once.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
public final class DatumInputApiDocs {

	private DatumInputApiDocs() {
		// not available
	}

	/** An example token ID. */
	public static final String TOKEN_ID_EXAMPLE = "5Bt7IkWw42jw_peVVrbR";

	/** The description of the token ID of a credential or transform. */
	public static final String TOKEN_ID = """
			The ID of the security token the configuration was last saved with. Left out if it was last
			saved in the SolarUser web application.""";

	/**
	 * A note about who can change a credential or transform, in Markdown.
	 */
	public static final String SAVED_TOKEN_NOTE = UserApiDocs.SAVED_TOKEN_NOTE + " " + """
			Such a token cannot change or delete its own credential or transform either while an
			endpoint that was not last saved with the same token uses it.""";

	/** A note about who can change an authorization, in Markdown. */
	public static final String ENDPOINT_AUTHORIZATION_TOKEN_NOTE = """
			A token whose security policy has any restriction can only change or delete authorizations
			of endpoints that were last saved with the same token. Any other gets a `403`
			response.""";

	/** A note about the datum that can be posted, in Markdown. */
	public static final String ENDPOINT_POLICY_NOTE = """
			The endpoint only saves datum for the nodes and sources that the security policy of the
			token it was last saved with allows, at the time the data is posted. A post with any other
			datum is refused, and nothing in it is saved. All posts are refused after the token is
			disabled or expired, and the token cannot be deleted. An endpoint that was last saved in
			the SolarUser web application does not have these limits.""";

	/** A note about the node and source of an endpoint, in Markdown. */
	public static final String ENDPOINT_NODE_SOURCE_NOTE = """
			A `nodeId` or `sourceId` that the policy does not allow gets a `403` response.""";

	/** An example endpoint ID. */
	public static final String ENDPOINT_ID_EXAMPLE = "d4f3d589-31fd-4005-b780-b0593f943910";

	/** A note about credentials that do not exist, in Markdown. */
	public static final String UNKNOWN_CREDENTIAL_NOTE = """
			A credential that does not exist, or belongs to another account, gets a `403`
			response.""";

	/** A note about transforms that do not exist, in Markdown. */
	public static final String UNKNOWN_TRANSFORM_NOTE = """
			A transform that does not exist, or belongs to another account, gets a `403`
			response.""";

	/** A note about endpoints that do not exist, in Markdown. */
	public static final String UNKNOWN_ENDPOINT_NOTE = """
			An endpoint that does not exist, or belongs to another account, gets a `403`
			response.""";

	/** A note about authorizations that do not exist, in Markdown. */
	public static final String UNKNOWN_AUTHORIZATION_NOTE = """
			An authorization that does not exist gets a `403` response.""";

	/** A note about saving a transform, in Markdown. */
	public static final String TRANSFORM_SAVE_NOTE = """
			The transform service and its settings are not checked: use one of the preview methods to
			find out if the transform works.""";

	/** A note about the result of a preview, in Markdown. */
	public static final String PREVIEW_NOTE = """
			The transform runs as it would for posted data, but no datum are saved. The response is a
			`200` as well if the conversion fails: `message` then says what is wrong. Security policies
			are not checked, so a preview can show datum that a post would be refused for.""";

	/** A note about the length and content types of the data, in Markdown. */
	public static final String PREVIEW_DATA_NOTE = """
			As for posted data, the data can be up to 8 KB, after it is uncompressed. The XSLT service
			converts data with the content type `application/json`, `application/xml`, or `text/xml`, or
			one that ends with `+json` or `+xml`. Data that is longer or has any other type gets a `422`
			response.""";

	/** A note about the content type of an endpoint, in Markdown. */
	public static final String ENDPOINT_CONTENT_TYPE_NOTE = """
			If the endpoint has a `requestContentType`, that is used instead of the content type
			given.""";

	/** A note about the transform used with an endpoint, in Markdown. */
	public static final String PREVIEW_ENDPOINT_NOTE = """
			The transform of the endpoint itself is not used, so any transform can be tried with its
			other settings.""";

}
