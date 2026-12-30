/* ==================================================================
 * ExpireApiDocs.java - 27/12/2026 8:20:00 am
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

package net.solarnetwork.central.reg.web.domain.expire;

import net.solarnetwork.central.reg.web.domain.UserApiDocs;
import net.solarnetwork.central.web.domain.ApiDocs;

/**
 * Datum expire and delete API documentation text and links.
 *
 * <p>
 * These constants can be used in OpenAPI annotations, so wording shared by many
 * API methods is written once.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
public final class ExpireApiDocs {

	private ExpireApiDocs() {
		// not available
	}

	/** An example policy ID. */
	public static final String POLICY_ID_EXAMPLE = "6";

	/** An example security token ID. */
	public static final String TOKEN_ID_EXAMPLE = "5Bt7IkWw42jw_peVVrbR";

	/** An example job ID. */
	public static final String JOB_ID_EXAMPLE = "7d8a3ad7-0c2c-44ab-b708-6555296f4af3";

	/** An example stream ID. */
	public static final String STREAM_ID_EXAMPLE = "f59d583e-f5a9-48e4-9b00-f837ca87b5b7";

	/** The identifier of the only policy service there is. */
	public static final String SERVICE_ID = "net.solarnetwork.central.user.expire.standard.DefaultUserExpireDataFilterService";

	/** The policy name description, in Markdown. */
	public static final String NAME = "A name for the policy.";

	/** The policy service identifier description, in Markdown. */
	public static final String SERVICE_IDENTIFIER = "The type of policy, which is always `" + SERVICE_ID
			+ "`.";

	/** The policy active flag description, in Markdown. */
	public static final String ACTIVE = """
			`true` if the policy is applied. A policy that is not active can still be previewed.""";

	/** The policy expire days description, in Markdown. */
	public static final String EXPIRE_DAYS = """
			The age of the datum to delete, in days. It is counted back from the start of the current
			day, in the time zone of each node.""";

	/** The policy node IDs description, in Markdown. */
	public static final String POLICY_NODE_IDS = """
			The IDs of the nodes whose datum the policy applies to. If left out, the policy applies to
			all the nodes of the account. An empty list matches no nodes, and nodes that are not the
			account's are ignored.""";

	/** The policy source IDs description, in Markdown. */
	public static final String POLICY_SOURCE_IDS = "The source IDs, or " + ApiDocs.WILDCARD_PATTERN_LINK
			+ """
					s, of the datum the policy applies to. If left out, the policy applies to all the sources of
					the nodes. An empty list matches no sources.""";

	/** The policy aggregation key description, in Markdown. */
	public static final String POLICY_AGGREGATION_KEY = """
			The largest aggregate datum to delete along with the datum they are computed from: `15m` for
			15 minutes, `h` for hours, `d` for days, or `M` for months. All the smaller aggregates are
			deleted too, so `d` deletes days, hours, and 15 minutes. Use `0` to delete only the datum
			themselves, and keep all their aggregates. The list aggregation types method gives these
			keys with a name.""";

	/** A note about the tokens that can access a policy, in Markdown. */
	public static final String TOKEN_ACCESS_NOTE = """
			If the token's security policy has `nodeIds` or `sourceIds`, then the token can only use
			datum expire policies that match nothing else, so they must name the nodes or sources they
			apply to.""";

	/** A note about policies saved with a token, in Markdown. */
	public static final String TOKEN_LIMIT_NOTE = """
			A policy also keeps to the security policy of the token it was last saved with, as it is
			when the datum are deleted. If that token has expired or was disabled, then the policy
			deletes nothing until it is saved again, and a user event tagged `error` is added each time it
			is skipped. The token cannot be deleted while the policy uses it.""";

	/** A note about policies that do not exist, in Markdown. */
	public static final String UNKNOWN_POLICY_NOTE = """
			A policy that does not exist, or belongs to another account, gets a `403` response.""";

	/** A note about slow counts, in Markdown. */
	public static final String SLOW_COUNT_NOTE = """
			Counting a very large number of datum can take too long for one request, which then gets a
			`504` response.""";

	/** The criteria that choose the datum to delete, in Markdown. */
	public static final String DELETE_CRITERIA_NOTE = """
			A date range is required, as both `localStartDate` and `localEndDate`. **All the nodes of
			the account are matched if no node ID is given**, and all the sources of the nodes if no
			source ID is given. A node that is not one of the account's gets a `403` response.""";

	/** The datum delete aggregates behavior, in Markdown. */
	public static final String DELETE_AGGREGATES_NOTE = """
			The aggregates computed from the datum are always deleted too. Those of an hour, day, or
			month that is only partly in the date range are computed again, from the datum that are left.
			A datum stream that has no datum in the date range is not changed: any aggregates it has
			there are kept.""";

	/**
	 * The delete dates time zone description, in Markdown, to follow a date.
	 */
	public static final String LOCAL_DATE_NOTE = ApiDocs.DATE_FORMS
			+ ". The date is interpreted in the time zone of each node.";

	/** A link to the job states, in Markdown. */
	public static final String JOB_STATE_LINK = "[state](" + UserApiDocs.ENUMERATED_TYPES_URL
			+ "#claimable-job-state-type)";

	/** The time jobs are kept, in Markdown. */
	public static final String JOB_RETENTION_NOTE = """
			Jobs are removed some hours after they complete.""";

}
