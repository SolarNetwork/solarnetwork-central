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
			wrong.""";

	/** A note about the length and content types of the data, in Markdown. */
	public static final String PREVIEW_DATA_NOTE = """
			As for posted messages, the data can be up to 8 KB. The XSLT service converts data with the
			content type `application/json`, `application/xml`, or `text/xml`, or one that ends with
			`+json` or `+xml`. Any other type gets a `422` response.""";

}
