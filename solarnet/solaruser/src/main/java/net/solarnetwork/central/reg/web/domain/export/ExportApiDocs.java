/* ==================================================================
 * ExportApiDocs.java - 27/12/2026 10:00:00 pm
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

package net.solarnetwork.central.reg.web.domain.export;

import net.solarnetwork.central.reg.web.domain.UserApiDocs;
import net.solarnetwork.central.web.domain.ApiDocs;

/**
 * Datum export API documentation text and links.
 *
 * <p>
 * These constants can be used in OpenAPI annotations, so wording shared by many
 * API methods is written once.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
public final class ExportApiDocs {

	private ExportApiDocs() {
		// not available
	}

	/** An example export configuration ID. */
	public static final String EXPORT_ID_EXAMPLE = "14";

	/** An example data configuration ID. */
	public static final String DATA_ID_EXAMPLE = "11";

	/** An example output configuration ID. */
	public static final String OUTPUT_ID_EXAMPLE = "12";

	/** An example destination configuration ID. */
	public static final String DESTINATION_ID_EXAMPLE = "13";

	/** An example security token ID. */
	public static final String TOKEN_ID_EXAMPLE = "5Bt7IkWw42jw_peVVrbR";

	/** An example task ID. */
	public static final String TASK_ID_EXAMPLE = "0968234c-0c6e-4a14-8e7b-9148f7e41080";

	/** The identifier of the only data service there is. */
	public static final String DATA_SERVICE_ID = "net.solarnetwork.central.datum.export.standard.DefaultDatumExportDataFilterService";

	/** The identifier of the CSV output service. */
	public static final String CSV_SERVICE_ID = "net.solarnetwork.central.datum.export.standard.CsvDatumExportOutputFormatService";

	/** The identifier of the S3 destination service. */
	public static final String S3_SERVICE_ID = "net.solarnetwork.central.datum.export.dest.s3.S3DatumExportDestinationService";

	/** The data service identifier description, in Markdown. */
	public static final String DATA_SERVICE_IDENTIFIER = "The type of data configuration, which is always `"
			+ DATA_SERVICE_ID + "`.";

	/** The output service identifier description, in Markdown. */
	public static final String OUTPUT_SERVICE_IDENTIFIER = """
			The output format, as the `id` of one of the services of the list output formats method.""";

	/** The destination service identifier description, in Markdown. */
	public static final String DESTINATION_SERVICE_IDENTIFIER = """
			The kind of destination, as the `id` of one of the services of the list destinations method.""";

	/** A note about services that are not supported, in Markdown. */
	public static final String UNSUPPORTED_SERVICE_NOTE = " Any other value gets a `422` response.";

	/** The output service properties description, in Markdown. */
	public static final String OUTPUT_SERVICE_PROPERTIES = """
			The settings of the output format, by their keys. The list output formats method gives the
			settings of each format, as its `settingSpecifiers`.""";

	/** The destination service properties description, in Markdown. */
	public static final String DESTINATION_SERVICE_PROPERTIES = """
			The settings of the destination, by their keys. The list destinations method gives the
			settings of each destination, as its `settingSpecifiers`, and the
			[wiki](""" + UserApiDocs.DATUM_EXPORT_API_URL + """
			#list-destinations) describes them in detail. The URL of an FTP or HTTP destination is
			required, and its host must have a public address, or the export fails. The path of an S3
			destination is required, and must be on AWS S3: other S3 compatible services are refused.""";

	/** The secret settings description, in Markdown. */
	public static final String SECRET_PROPERTIES_NOTE = """
			Secret settings, like a password, are only ever given as a digest.""";

	/** The compression type description, in Markdown. */
	public static final String COMPRESSION_TYPE_KEY = """
			How to compress the output: `n` for not at all, `g` for GZIP, or `x` for XZ. The list
			compression types method gives these keys with a name.""";

	/** The schedule key description, in Markdown. */
	public static final String SCHEDULE_KEY = """
			How often to export: `h` for each hour, `d` for each day, `w` for each week, or `m` for each
			month. The list schedule types method gives these keys with a name.""";

	/** The node IDs description, in Markdown. */
	public static final String NODE_IDS = """
			The IDs of the nodes to export datum of. If left out, or empty, the datum of all the nodes of
			the account are exported.""";

	/** The source IDs description, in Markdown. */
	public static final String SOURCE_IDS = "The source IDs, or " + ApiDocs.WILDCARD_PATTERN_LINK + """
			s, to export datum of. If left out, the datum of all the sources of the nodes are exported.
			An empty list matches no sources.""";

	/** The aggregation description, in Markdown. */
	public static final String AGGREGATION = "The " + ApiDocs.AGGREGATION_TYPE_LINK + """
			 to export. If left out, or `None`, the datum themselves are exported. `Minute` is not
			supported.""";

	/** The aggregation key description, in Markdown. */
	public static final String AGGREGATION_KEY = """
			The key of the aggregation type, which can be used in place of `aggregation`. The list
			aggregation types method gives the keys with a name.""";

	/** The reading type description, in Markdown. */
	public static final String READING_TYPE = "Export reading-style data, with this [datum reading type]("
			+ ApiDocs.QUERY_ENUMERATED_TYPES_URL + """
					#datum-reading-types). With an `aggregation`, only the `Hour`, `Day`, and `Month`
					aggregations, and the `Difference` reading type, are supported. See the
					[SolarNet aggregation](""" + ApiDocs.AGGREGATION_GUIDE_URL
			+ ") guide for more info.";

	/** The JSON date forms, in Markdown. */
	public static final String DATE_FORM = """
			as the number of milliseconds since the epoch, or in `yyyy-MM-dd HH:mm` form in the UTC time
			zone. Seconds can be added, and a `T` can be used in place of the space.""";

	/** The JSON local date forms, in Markdown. */
	public static final String LOCAL_DATE_FORM = """
			in `yyyy-MM-dd HH:mm` form, in the time zone of each node. Use it in place of the date without
			`local` in its name, not with it.""";

	/** A note about configurations that do not exist, in Markdown. */
	public static final String UNKNOWN_CONFIGURATION_NOTE = """
			A configuration that does not exist, or belongs to another account, gets a `403` response.""";

	/** A note about configurations that are in use, in Markdown. */
	public static final String IN_USE_NOTE = """
			One that an export configuration still uses is not deleted, and gets a `422` response. One
			that does not exist is ignored.""";

	/**
	 * A note about the tokens that can change a configuration that exports use,
	 * in Markdown.
	 */
	public static final String SAVED_TOKEN_NOTE = UserApiDocs.SAVED_TOKEN_NOTE + " " + """
			Such a token cannot change or delete its own configuration either while an export
			configuration that was not last saved with the same token uses it.""";

	/**
	 * A note about the datum a token can save a configuration for, in Markdown.
	 */
	public static final String TOKEN_ACCESS_NOTE = """
			If the token's security policy has `nodeIds` or `sourceIds`, then the data configuration must
			match nothing else, so it must name the nodes or sources to export.""";

	/**
	 * The token ID description of a configuration that exports use, in
	 * Markdown.
	 */
	public static final String TOKEN_ID = """
			The ID of the security token the configuration was last saved with. Left out if it was last
			saved in the SolarUser web application.""";

	/** A note about the limits of the token used for an export, in Markdown. */
	public static final String TOKEN_LIMIT_NOTE = """
			Only the datum that the `nodeIds` and `sourceIds` of the token's security policy allow, as
			they are when the export runs, are exported.""";

	/** A note about how an ad hoc export runs, in Markdown. */
	public static final String TASK_NOTE = """
			The response is the new task, which is queued and runs some minutes later. Use the list ad hoc
			export tasks method to find out when it is done. The task also adds user events with the tags
			`datum` and `export`, and `error` if it fails.""";

	/** A note about ad hoc exports that are not complete, in Markdown. */
	public static final String TASK_INCOMPLETE_NOTE = """
			A request without a start and end date, an output, or a destination gets a `422` response, and
			so does one with an end date that is not after the start date, or with a service that is not
			supported.""";

	/** A link to the task states, in Markdown. */
	public static final String TASK_STATE_LINK = "[state](" + UserApiDocs.ENUMERATED_TYPES_URL
			+ "#datum-export-task-state-type)";

}
