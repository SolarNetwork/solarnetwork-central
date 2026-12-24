/* ==================================================================
 * InstructionApiDocs.java - 25/12/2026 10:28:40 am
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

package net.solarnetwork.central.reg.web.domain.instruction;

import net.solarnetwork.central.reg.web.domain.UserApiDocs;
import net.solarnetwork.central.web.domain.ApiDocs;

/**
 * Node instruction API documentation text and links.
 *
 * <p>
 * These constants can be used in OpenAPI annotations, so wording shared by many
 * API methods is written once.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
public final class InstructionApiDocs {

	private InstructionApiDocs() {
		// not available
	}

	/** A Markdown link to the node instruction topic documentation. */
	public static final String TOPICS_LINK = "[node instruction topics]("
			+ UserApiDocs.ENUMERATED_TYPES_URL + "#node-instruction-topics)";

	/** A Markdown link to the node instruction state documentation. */
	public static final String STATE_LINK = "[instruction state](" + UserApiDocs.ENUMERATED_TYPES_URL
			+ "#node-instruction-state-type)";

	/** The node ID description, for a form, in Markdown. */
	public static final String FORM_NODE_ID = """
			The ID of the node to give the instruction to. Required unless `nodeIds` is given.""";

	/** The node IDs description, for a form, in Markdown. */
	public static final String FORM_NODE_IDS = """
			A comma-delimited list of node IDs, to give the same instruction to many nodes: one
			instruction is queued for each node. This takes precedence over `nodeId`.""";

	/** The node ID description, for JSON, in Markdown. */
	public static final String NODE_ID = "The ID of the node to give the instruction to.";

	/** The topic description, in Markdown. */
	public static final String TOPIC = """
			The instruction topic, which tells the node what to do. SolarNetwork accepts any topic: see
			""" + TOPICS_LINK + " for the standard ones, and the parameters they accept.";

	/** The effect of an expiration date, in Markdown, to follow its form. */
	public static final String EXPIRATION_EFFECT = """
			 If the instruction is not `Completed` or `Declined` by then, SolarNetwork changes its state
			to `Declined`, usually within a minute, and gives it a `message` result parameter of
			`Expired`.""";

	/** The expiration date description, for a form, in Markdown. */
	public static final String FORM_EXPIRATION_DATE = """
			The date the instruction expires, in `yyyy-MM-dd HH:mm:ss'Z'` form in the UTC time zone. The
			time, the seconds, and the `Z` are optional, and a `T` can be used in place of the space."""
			+ EXPIRATION_EFFECT;

	/** The expiration date description, for JSON, in Markdown. */
	public static final String EXPIRATION_DATE = """
			The date the instruction expires, in `yyyy-MM-dd HH:mm:ss'Z'` form in the UTC time zone, as an
			ISO 8601 date with a time zone, or as a number of milliseconds since the epoch."""
			+ EXPIRATION_EFFECT;

	/** An example expiration date. */
	public static final String EXPIRATION_DATE_EXAMPLE = "2026-12-26 09:00:00Z";

	/** The maximum wait description, in Markdown. */
	public static final String RESULT_MAX_WAIT = """
			The maximum number of milliseconds to wait for the instruction to finish, up to `60000`. The
			response is not delayed at all if this is less than `100`.""";

	/** A note on access to the nodes of an instruction, in Markdown. */
	public static final String NODE_ACCESS_NOTE = """
			Every node must be one of the account's. If any is not, the response is a `403`, and no
			instruction is queued.""";

	/** A note on the use of a topic in the request path, in Markdown. */
	public static final String TOPIC_PATH_NOTE = """
			With the topic in the path, the `apiPaths` of a token's
			""" + ApiDocs.SECURITY_POLICY_LINK + """
			 can restrict which topics the token can use. A `topic` in the request body is
			ignored.""";

	/** The ID of one node to list the instructions of, in Markdown. */
	public static final String LIST_NODE_ID = """
			The ID of a node to list the instructions of. Required unless `nodeIds` is given.""";

	/** The IDs of nodes to list the instructions of, in Markdown. */
	public static final String LIST_NODE_IDS = """
			A list of node IDs to list the instructions of. This takes precedence over `nodeId`.
			""" + ApiDocs.LIST_FORMS;

}
