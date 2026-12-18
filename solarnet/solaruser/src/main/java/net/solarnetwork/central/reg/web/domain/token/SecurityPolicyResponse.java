/* ==================================================================
 * SecurityPolicyResponse.java - 18/12/2026 10:54:05 am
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

package net.solarnetwork.central.reg.web.domain.token;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.web.domain.ApiDocs;

/**
 * A security policy.
 *
 * <p>
 * This is an API documentation type only: nothing implements it. It describes
 * the policy of a token, and the request bodies that set one.
 * </p>
 *
 * <p>
 * The {@code minLocationPrecision} and {@code locationPrecisions} properties
 * are left out.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "SecurityPolicy",
		description = "A security policy, which restricts what a token can "
				+ "access. A policy allows everything by default: each property that is given adds a "
				+ "restriction. See " + ApiDocs.SECURITY_POLICY_LINK + ".")
@JsonPropertyOrder({ "nodeIds", "sourceIds", "minAggregation", "aggregations", "nodeMetadataPaths",
		"userMetadataPaths", "apiPaths", "notAfter", "refreshAllowed" })
public interface SecurityPolicyResponse {

	/**
	 * Get the node IDs.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The IDs of the nodes the token can access. If not given, all the nodes of the
			account are allowed.""", example = "[123, 234]")
	Long[] getNodeIds();

	/**
	 * Get the source IDs.
	 *
	 * @return the value
	 */
	@Schema(description = "The datum source IDs the token can access, as "
			+ ApiDocs.WILDCARD_PATTERN_LINK + "s. Access to a source also allows its metadata. "
			+ "If not given, all sources are allowed.", example = "[\"/power/**\"]")
	String[] getSourceIds();

	/**
	 * Get the minimum aggregation.
	 *
	 * @return the value
	 */
	@Schema(description = "The most detailed " + ApiDocs.AGGREGATION_TYPE_LINK
			+ " the token can read. A query for more detailed data, including raw datum, "
			+ "is given this aggregation instead. If given, `aggregations` is ignored.",
			allowableValues = { "FiveMinute", "TenMinute", "FifteenMinute", "ThirtyMinute", "Hour",
					"HourOfDay", "SeasonalHourOfDay", "HourOfYear", "Day", "DayOfWeek",
					"SeasonalDayOfWeek", "DayOfYear", "Week", "WeekOfYear", "Month", "Year",
					"RunningTotal" })
	String getMinAggregation();

	/**
	 * Get the aggregations.
	 *
	 * @return the value
	 */
	@Schema(description = "The " + ApiDocs.AGGREGATION_TYPE_LINK
			+ "s the token can read, when `minAggregation` is not given. A query for any other "
			+ "aggregation, including raw datum, is denied.", example = "[\"Hour\", \"Day\"]")
	String[] getAggregations();

	/**
	 * Get the node metadata paths.
	 *
	 * @return the value
	 */
	@Schema(description = "The **node** metadata paths the token can " + "access, as "
			+ ApiDocs.WILDCARD_PATTERN_LINK + "s. The metadata is treated like a "
			+ "path, with object keys as the path segments. If not given, all node metadata "
			+ "is allowed.", example = "[\"/pm/**\"]")
	String[] getNodeMetadataPaths();

	/**
	 * Get the user metadata paths.
	 *
	 * @return the value
	 */
	@Schema(description = "The **user** metadata paths the token can " + "access, as "
			+ ApiDocs.WILDCARD_PATTERN_LINK + "s. The metadata is treated like a "
			+ "path, with object keys as the path segments. If not given, all user metadata "
			+ "is allowed.", example = "[\"/pm/**\"]")
	String[] getUserMetadataPaths();

	/**
	 * Get the API paths.
	 *
	 * @return the value
	 */
	@Schema(description = "The API paths the token can access, as " + ApiDocs.WILDCARD_PATTERN_LINK
			+ "s. A path starts after the `/pub` or `/sec` "
			+ "segment of a SolarNetwork API URL. A request is allowed when **some** pattern "
			+ "matches its path. A pattern that starts with `!` is negated: it matches the paths "
			+ "that do not match the rest of the pattern. If not given, all paths are allowed.",
			example = "[\"/datum/**\"]")
	String[] getApiPaths();

	/**
	 * Get the expiry date.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The date after which the token is no longer valid, as milliseconds since the Unix
			epoch. If not given, the token does not expire.""", example = "1798761600000")
	Long getNotAfter();

	/**
	 * Get the refresh allowed flag.
	 *
	 * @return the value
	 */
	@Schema(description = "If `true`, an application given a " + ApiDocs.SIGNING_KEY_LINK
			+ " rather than the token secret can refresh the key, as long as the token has not "
			+ "expired. If not given, `true` is assumed.")
	Boolean getRefreshAllowed();

}
