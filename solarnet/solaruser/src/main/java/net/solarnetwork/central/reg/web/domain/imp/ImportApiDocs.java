/* ==================================================================
 * ImportApiDocs.java - 29/12/2026 7:30:00 am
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

package net.solarnetwork.central.reg.web.domain.imp;

import net.solarnetwork.central.reg.web.domain.UserApiDocs;
import net.solarnetwork.central.web.domain.ApiDocs;

/**
 * Datum import API documentation text and links.
 *
 * <p>
 * These constants can be used in OpenAPI annotations, so wording shared by many
 * API methods is written once.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
public final class ImportApiDocs {

	private ImportApiDocs() {
		// not available
	}

	/** An example job ID. */
	public static final String JOB_ID_EXAMPLE = "7e426ffb-5928-420d-90c6-c7c0404c6da1";

	/** An example group key. */
	public static final String GROUP_KEY_EXAMPLE = "4dff899d-0fee-47e1-8f74-a0e74941ac1f";

	/** An example time zone. */
	public static final String TIME_ZONE_EXAMPLE = "America/New_York";

	/** The identifier of the basic CSV input format service. */
	public static final String BASIC_CSV_SERVICE_ID = "net.solarnetwork.central.datum.imp.standard.BasicCsvDatumImportInputFormatService";

	/** A link to the job states, in Markdown. */
	public static final String JOB_STATE_LINK = "[state](" + UserApiDocs.ENUMERATED_TYPES_URL
			+ "#datum-import-task-state-type)";

	/** The job name description, in Markdown. */
	public static final String NAME = "A name for the import.";

	/** The batch size description, in Markdown. */
	public static final String BATCH_SIZE = """
			How many datum to save at a time. If the import fails, the datum of the batches before are
			kept. With `1`, every datum before the problem is kept. If left out, or less than `1`,
			nothing is kept unless the whole import succeeds. Between 1,000 and 10,000 is a good size
			for a large file, and `1` for a Cloud Integrations datum stream.""";

	/** The group key description, in Markdown. */
	public static final String GROUP_KEY = """
			Jobs with the same group key run one after the other, in the order they were submitted.
			Other jobs can run at the same time. Use the same key for imports of the same sources, as
			they can fail if they save the same datum at the same time.""";

	/** The format name description, in Markdown. */
	public static final String FORMAT_NAME = "A name for the input format configuration.";

	/** The time zone description, in Markdown. */
	public static final String TIME_ZONE_ID = """
			The time zone of the dates in the data. If left out, the date format must include a time
			zone or offset. If given, a time zone or offset in the data is ignored.""";

	/** The service identifier description, in Markdown. */
	public static final String SERVICE_IDENTIFIER = """
			The input format, as the `id` of one of the services of the list input formats method.""";

	/** The service properties description, in Markdown. */
	public static final String SERVICE_PROPERTIES = """
			The settings of the input format, by their keys. The list input formats method gives the
			settings of each format, as its `settingSpecifiers`, and the
			[wiki](""" + UserApiDocs.DATUM_IMPORT_API_URL + """
			#input-formats) describes them in detail. A setting that is left out has its default
			value.""";

	/** A note about how the data is read, in Markdown. */
	public static final String DATA_NOTE = """
			The data is UTF-8 text, or that compressed with bzip2, gzip, lz4, or xz, which is detected.
			It can be encoded as Base64, if the part has a `Content-Transfer-Encoding: base64` header.
			The whole request can be up to 20 MB.""";

	/** The data of the CSV submit example, in Markdown. */
	public static final String CSV_DATA_EXAMPLE = """
			The CSV example reads a file like this:

			```
			nodeId,sourceId,created,i,a
			123,/meter/1,2026-01-01 00:00:00,"{""watts"":1500}","{""wattHours"":10200}"
			123,/meter/1,2026-01-01 01:00:00,"{""watts"":1480}","{""wattHours"":11690}"
			```""";

	/** A note about configurations that are refused, in Markdown. */
	public static final String CONFIGURATION_NOTE = """
			A configuration that can never work gets a `422` response that says why: for example an
			input format that does not exist, a time zone or date format that is not valid, or a cloud
			datum stream that is not complete. The data itself is not checked. To find a setting that
			does not fit the data, such as the wrong column, stage the job and preview it.""";

	/** A note about the limits of the token used for an import, in Markdown. */
	public static final String TOKEN_LIMIT_NOTE = """
			An import can only add datum to the nodes of the account. If the token's
			""" + ApiDocs.SECURITY_POLICY_LINK + """
			 has `nodeIds` or `sourceIds`, as they are when the import runs, it can only add datum to
			those. Any other datum makes the import fail.""";

	/** A note about the limits of the token of a job, in Markdown. */
	public static final String JOB_TOKEN_LIMIT_NOTE = """
			The import is limited by the security policy of the token the job was submitted or last
			updated with, not by that of the token of this request.""";

	/** A note about the tokens that can change a job, in Markdown. */
	public static final String SAVED_TOKEN_NOTE = """
			A token whose security policy has any restriction can only change, confirm, or delete a job
			that was submitted or last updated with the same token. Any other gets a `403`
			response.""";

	/** A note about jobs that do not exist, in Markdown. */
	public static final String UNKNOWN_JOB_NOTE = """
			A job that does not exist, or belongs to another account, gets a `403` response.""";

}
