/* ==================================================================
 * QueryApiDocs.java - 16/12/2026 6:10:11 pm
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

package net.solarnetwork.central.query.web.domain;

import net.solarnetwork.central.web.domain.ApiDocs;

/**
 * SolarQuery API documentation text and links.
 *
 * <p>
 * These constants can be used in OpenAPI annotations, so wording shared by many
 * SolarQuery API methods is written once.
 * </p>
 *
 * @author matt
 * @version 1.1
 */
public final class QueryApiDocs {

	private QueryApiDocs() {
		// not available
	}

	/** The SolarQuery API wiki page URL. */
	public static final String QUERY_API_URL = ApiDocs.WIKI_URL + "SolarQuery-API";

	/** The SolarQuery Stream API wiki page URL. */
	public static final String STREAM_API_URL = ApiDocs.WIKI_URL + "SolarQuery-Stream-API";

	/** The implicit start date of most recent queries, in Markdown. */
	public static final String MOST_RECENT_START_NOTE = """
			If no `startDate` or `localStartDate` is given, an implicit `startDate` **90 days**
			before the query execution date is assumed, so only sources that have posted within the
			past 90 days are returned.""";

	/** The default sort order of the stream methods, in Markdown. */
	public static final String STREAM_SORT_NOTE = """
			The default order is `stream` then `created`, both ascending. Sorting can slow the query
			down: the fastest order is `stream` then `created`.""";

	/**
	 * The API description, in Markdown.
	 *
	 * <p>
	 * This is not a constant expression, so annotations cannot use it.
	 * </p>
	 */
	public static final String API_DESCRIPTION = """
			The SolarQuery API provides methods to query the data collected via SolarNodes or
			[Cloud Integrations](%1$sCloud-Integrations). All dates and times are represented in the
			Gregorian calendar system. See the [SolarQuery API](%1$sSolarQuery-API) wiki page for
			more information.

			## Access paths

			API methods are usually offered under both `/pub` and `/sec` paths. The former is for
			SolarNodes that publicly share their data, and the latter is for SolarNodes that require
			a secure authentication token to access their data. Each method is listed once here:
			choose the path with the `access` server variable. Methods under a `/sec` path must be
			signed with a security token: see
			[SolarNet API authentication](%1$sSolarNet-API-authentication-scheme-V2).

			## Response formats

			The response format is chosen with the `Accept` HTTP header: JSON (`application/json`),
			CBOR (`application/cbor`), or XML (`text/xml`). Methods whose results are a list of flat
			records also offer CSV (`text/csv`), and some methods offer a different set. Most
			responses are a [general response object](%2$s#general-response), with `success`,
			`message`, and `data` properties.

			## Dates

			Dates in requests are parsed as described in [date parsing](%2$s#date-parsing), and
			dates in responses are formatted as described in [date formatting](%2$s#date-formatting).
			The two differ: for example a request date with a fraction of a second needs exactly 3
			digits, while a response date has only the digits needed, and none when the fraction is
			zero.

			## Rate limiting

			Requests are rate limited. A request over the limit gets a `429` response: see
			[API rate limiting](%1$sSolarNet-API-rate-limiting).""".formatted(ApiDocs.WIKI_URL,
			ApiDocs.SOLARNET_GLOBAL_OBJECTS_URL);

	/** The reading type description, in Markdown. */
	public static final String READING_TYPE_DESCRIPTION = """
			The type of reading to perform:

			| Type | Description |
			|:-----|:------------|
			| `Difference` | Find datum nearest to _and not after_ the given start and end dates, and \
			compute the difference between them. The `tolerance` is **not** used, and the query can \
			return datum far before the given dates. |
			| `DifferenceWithin` | Find datum nearest to _and within_ the given start and end dates, \
			and compute the difference between them. The `tolerance` is **not** used, and the query \
			never returns datum before the start date or after the end date. |
			| `NearestDifference` | Like `Difference`, but the `tolerance` limits how far in time from \
			the start and end dates the query looks. |
			| `CalculatedAt` | Derive a reading from the datum nearest before and after the given start \
			date. |
			| `CalculatedAtDifference` | Derive readings like `CalculatedAt` for the start and end \
			dates, and compute the difference between them. |
			""";

	/** The tolerance description, in Markdown. */
	public static final String TOLERANCE_DESCRIPTION = """
			An optional time period to restrict how far in time the query is allowed to look for
			matching raw datum, applied to both the start and end dates. The syntax is an
			[ISO 8601](https://en.wikipedia.org/wiki/ISO_8601#Durations) period of days, weeks,
			months or years, such as `P1D` or `P1M`. A period with a time part, such as `PT12H`, is
			not supported. Generally the shorter the period, the faster the query can execute.""";

	/** The rollup type description, in Markdown. */
	public static final String ROLLUP_TYPE_DESCRIPTION = """
			If `readingType` is `Difference` and `aggregation` is also given, `All` rolls the
			aggregate results up into a single value per stream. The effect is like a query without
			an `aggregation`, but the query rolls up existing aggregate records and may run
			faster.""";

	/** The reading aggregation description, in Markdown. */
	public static final String READING_AGGREGATION_DESCRIPTION = "An optional "
			+ ApiDocs.AGGREGATION_TYPE_LINK + """
					. If given, one result per aggregate period between the start and end dates is
					returned, instead of one result for the whole range. Only the `Difference` reading
					type supports it.""";

	/** The reading notes, in Markdown. */
	public static final String READING_NOTES = """
			If no datum exists before a given start date, either because there is no data or none
			within the `tolerance` of the start date, the query includes the first available datum
			_within_ the given start and end dates. This can happen if datum are posted
			infrequently, or at the very start of a datum stream.""";

	/** The reading reset record note, in Markdown. */
	public static final String READING_RESET_NOTE = "Any `Reset` [datum auxiliary records]("
			+ ApiDocs.SOLARNET_GLOBAL_OBJECTS_URL
			+ "#datum-auxiliary) that match the criteria are taken into account.";

	/** The stream data layout description, in Markdown. */
	public static final String STREAM_DATA_DESCRIPTION = """
			The datum, each as an array of values without property names, in this order:

			1. **meta index**: the `0`-based index of the datum's stream in the `meta` array
			2. **timestamp**: a millisecond epoch, or for an aggregate a 2-element array of
			   `[start, end]` millisecond epochs, where `end` is `null` when the aggregate period
			   implies it
			3. **instantaneous properties**, in the order of the stream's `meta.i` array: for an
			   aggregate, each is a 4-element array of the average, count, minimum, and maximum
			4. **accumulating properties**, in the order of the stream's `meta.a` array: for an
			   aggregate, each is a 3-element array of the difference, the starting value, and the
			   ending value
			5. **status properties**, in the order of the stream's `meta.s` array
			6. **tags**, if any

			`null` is given for a property in the metadata that the datum does not have. See
			[datum stream datum](""" + ApiDocs.QUERY_GLOBAL_OBJECTS_URL + """
			#datum-stream-datum) and [datum stream aggregate](""" + ApiDocs.QUERY_GLOBAL_OBJECTS_URL
			+ "#datum-stream-aggregate).";

	/** The stream response media types note, in Markdown. */
	public static final String STREAM_MEDIA_NOTE = """
			The response is streamed as JSON, CBOR, or CSV, by the `Accept` header. JSON is the
			default, used when the header is missing or accepts any type. The response is compressed
			with gzip when the `Accept-Encoding` header includes `gzip`. The number of results is
			not limited by default, so be prepared for large results.""";

}
