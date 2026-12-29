/* ==================================================================
 * ApiDocs.java - 16/12/2026 6:10:11 pm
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

package net.solarnetwork.central.web.domain;

/**
 * Shared API documentation text and links.
 *
 * <p>
 * These constants can be used in OpenAPI annotations, so wording shared by many
 * API methods is written once.
 * </p>
 *
 * @author matt
 * @version 1.2
 */
public final class ApiDocs {

	private ApiDocs() {
		// not available
	}

	/** The SolarNetwork wiki URL, ending with a slash. */
	public static final String WIKI_URL = "https://github.com/SolarNetwork/solarnetwork/wiki/";

	/** The SolarNet API global objects wiki page URL. */
	public static final String SOLARNET_GLOBAL_OBJECTS_URL = WIKI_URL + "SolarNet-API-global-objects";

	/** The SolarQuery API global objects wiki page URL. */
	public static final String QUERY_GLOBAL_OBJECTS_URL = WIKI_URL + "SolarQuery-API-global-objects";

	/** The SolarQuery API enumerated types wiki page URL. */
	public static final String QUERY_ENUMERATED_TYPES_URL = WIKI_URL + "SolarQuery-API-enumerated-types";

	/** The SolarNet aggregation guide wiki page URL. */
	public static final String AGGREGATION_GUIDE_URL = WIKI_URL + "SolarNet-aggregation";

	/** A Markdown link to the wildcard pattern documentation. */
	public static final String WILDCARD_PATTERN_LINK = "[wildcard pattern]("
			+ SOLARNET_GLOBAL_OBJECTS_URL + "#wildcard-patterns)";

	/** A Markdown link to the metadata filter documentation. */
	public static final String METADATA_FILTER_LINK = "[metadata filter](" + SOLARNET_GLOBAL_OBJECTS_URL
			+ "#metadata-filter)";

	/**
	 * A Markdown note about metadata filters that are not valid.
	 *
	 * @since 1.2
	 */
	public static final String METADATA_FILTER_NOTE = "A name or value in the filter can not contain "
			+ "parentheses. A filter that is not valid gets a `422` response.";

	/**
	 * A Markdown note about the types of values that metadata filters match in
	 * the database.
	 *
	 * @since 1.2
	 */
	public static final String METADATA_FILTER_VALUE_NOTE = "A value that looks like a number matches "
			+ "numbers only. The values `true` and `false` match both booleans and the same text. To "
			+ "match text only put the value in double quotes, such as `(code=\"5\")`. A value of another "
			+ "type counts as not equal. If there is no value then `<>` does not match, but `!` does.";

	/** A Markdown link to the datum stream alias documentation. */
	public static final String STREAM_ALIAS_LINK = "[datum stream alias](" + SOLARNET_GLOBAL_OBJECTS_URL
			+ "#datum-stream-alias)";

	/** A Markdown link to the aggregation type documentation. */
	public static final String AGGREGATION_TYPE_LINK = "[aggregation type](" + QUERY_ENUMERATED_TYPES_URL
			+ "#aggregation-types)";

	/** A Markdown link to the virtual ID documentation. */
	public static final String VIRTUAL_IDS_LINK = "[Virtual IDs](" + QUERY_GLOBAL_OBJECTS_URL
			+ "#virtual-id-queries)";

	/** A Markdown link to the security policy documentation. */
	public static final String SECURITY_POLICY_LINK = "[security policy](" + SOLARNET_GLOBAL_OBJECTS_URL
			+ "#security-policy)";

	/** A Markdown link to the signing key documentation. */
	public static final String SIGNING_KEY_LINK = "[signing key](" + WIKI_URL
			+ "SolarNet-API-authentication-scheme-V2#signing-key)";

	/** The accepted date forms, in Markdown. */
	public static final String DATE_FORMS = "in `YYYY-MM-dd` or `YYYY-MM-ddTHH:mm` form";

	/**
	 * A note that a list parameter may be given as a comma-delimited list, or
	 * by repeating the parameter.
	 */
	public static final String LIST_FORMS = "Give a comma-delimited list, or repeat the parameter.";

	/** A note on not mixing local and UTC date parameters, in Markdown. */
	public static final String DATE_STYLE_NOTE = """
			Use **either** the `local*Date` or `*Date` parameters; do not mix the two styles. For
			example, providing `localStartDate` and `endDate` parameters is not supported.""";

	/** The aggregation description, in Markdown. */
	public static final String AGGREGATION_DESCRIPTION = "An optional " + AGGREGATION_TYPE_LINK
			+ ". If not provided, then non-aggregated data is returned. See the [SolarNet aggregation]("
			+ AGGREGATION_GUIDE_URL + ") guide for more info.";

	/** The partial aggregation description, in Markdown. */
	public static final String PARTIAL_AGGREGATION_DESCRIPTION = "An optional " + AGGREGATION_TYPE_LINK
			+ " for partial aggregation results to be included, smaller than the `aggregation`. "
			+ "See the [partial aggregation](" + AGGREGATION_GUIDE_URL
			+ "#list-partial-aggregation) guide for more info.";

	/** The most recent flag description, in Markdown. */
	public static final String MOST_RECENT_DESCRIPTION = """
			If `true` then no date range is required, and the most recently posted datum for all
			matching streams is returned. This can also be combined with the `aggregation`
			parameter to return the most recent calculated aggregate values instead of raw datum
			(only the `Hour`, `Day`, and `Month` types are supported). Date parameters _may_ be
			included to restrict the results to the most recently available datum _within the
			given date range_.""";

	/** The maximum result count description, in Markdown. */
	public static final String MAX_DESCRIPTION = """
			A positive integer for the maximum number of results to return. The server might
			limit the number of returned results and ignore this value if it is too large.""";

	/**
	 * The {@code orderBy} parameter description, without the keys, in Markdown.
	 *
	 * @since 1.1
	 */
	public static final String ORDER_BY_DESCRIPTION = """
			A comma-delimited list of sort keys to sort the results by. Add `~` to the end of a key
			to sort by it in descending order. See [order by parameter](""" + SOLARNET_GLOBAL_OBJECTS_URL
			+ "#order-by-parameter).";

	/** The sort key description, without the keys, in Markdown. */
	public static final String SORT_KEY_DESCRIPTION = "The name of a property to sort the results by.";

	/** The sort parameter note, in Markdown. */
	public static final String SORT_NOTE = """
			The results can be sorted by up to two keys here; more can be added as
			`sorts[2].sortKey` and so on. See [sort query parameters](""" + QUERY_GLOBAL_OBJECTS_URL
			+ "#sort-query-parameters).";

}
