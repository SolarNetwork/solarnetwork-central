/* ==================================================================
 * InstructionInputApiDocs.java - 30/12/2026 3:30:00 pm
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

package net.solarnetwork.central.reg.web.domain.inin;

import net.solarnetwork.central.reg.web.domain.UserApiDocs;

/**
 * Instruction input API documentation text and links.
 *
 * <p>
 * These constants can be used in OpenAPI annotations, so wording shared by many
 * API methods is written once.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
public final class InstructionInputApiDocs {

	private InstructionInputApiDocs() {
		// not available
	}

	/** An example endpoint ID. */
	public static final String ENDPOINT_ID_EXAMPLE = "d4f3d589-31fd-4005-b780-b0593f943910";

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

	/** A note about the instructions that can be posted, in Markdown. */
	public static final String ENDPOINT_POLICY_NOTE = """
			The endpoint only gives instructions to the nodes that the security policy of the token it
			was last saved with allows, at the time a message is posted. A post with an instruction for
			any other node is refused, and none of its instructions are given. The transforms only get
			the user metadata that the policy allows. All posts are refused after the token is disabled
			or expired, and the token cannot be deleted. An endpoint that was last saved in the SolarUser
			web application does not have these limits.""";

	/** A note about the nodes and metadata of an endpoint, in Markdown. */
	public static final String ENDPOINT_NODES_METADATA_NOTE = """
			A node in `nodeIds`, or a `userMetadataPath`, that the policy does not allow gets a `403`
			response.""";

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
			The transform service and its settings are not checked: use the preview method of an
			endpoint to find out if the transform works.""";

	/** A note about deleting a transform, in Markdown. */
	public static final String TRANSFORM_DELETE_NOTE = """
			Endpoints that use it are kept, but their posts fail until they are saved with another
			transform. A transform that does not exist is ignored.""";

	/** A note about credentials that are not valid, in Markdown. */
	public static final String CREDENTIAL_SAVE_NOTE = """
			A username that the account already has gets a `422` response, with the code `DAO.00101`.
			So does an OAuth username that any account has.""";

	/** A note about the nodes of an endpoint, in Markdown. */
	public static final String ENDPOINT_NODES_NOTE = """
			The instructions of a post are only given if all of their nodes belong to the account.""";

	/** A note about the result of a preview, in Markdown. */
	public static final String PREVIEW_NOTE = """
			The transforms run as they would for a posted message, with a `preview` parameter that is
			`true`, but no node is given an instruction. The response transform gets the results that
			you provide in `instructionResults`.

			The response is a `200` as well if a conversion fails: `message` then says what is
			wrong. That is so too for a result with another `nodeId` than its instruction, or more
			results than instructions: the `instructions` then show what the results must be for.

			If the endpoint has a `userMetadataPath`, the transforms get only the metadata that your
			security token allows. A token that allows none of it gets a `403` response. Security
			policies are not checked otherwise, so a preview can show instructions that a post would
			be refused for.""";

	/** A note about the length and content types of the data, in Markdown. */
	public static final String PREVIEW_DATA_NOTE = """
			As for posted messages, the data can be up to 8 KB. The XSLT service converts data with the
			content type `application/json`, `application/xml`, or `text/xml`, or one that ends with
			`+json` or `+xml`. Data that is longer or has any other type gets a `422` response. If the
			endpoint has a `requestContentType`, that is used instead of the content type given.""";

}
