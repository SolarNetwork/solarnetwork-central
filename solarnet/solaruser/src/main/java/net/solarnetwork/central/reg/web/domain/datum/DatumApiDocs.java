/* ==================================================================
 * DatumApiDocs.java - 25/12/2026 7:03:23 am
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

package net.solarnetwork.central.reg.web.domain.datum;

import net.solarnetwork.central.reg.web.domain.UserApiDocs;
import net.solarnetwork.central.web.domain.ApiDocs;

/**
 * Datum auxiliary and maintenance API documentation text and links.
 *
 * <p>
 * These constants can be used in OpenAPI annotations, so wording shared by many
 * API methods is written once.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
public final class DatumApiDocs {

	private DatumApiDocs() {
		// not available
	}

	/** A Markdown link to the datum auxiliary type documentation. */
	public static final String AUXILIARY_TYPE_LINK = "[datum auxiliary type]("
			+ UserApiDocs.ENUMERATED_TYPES_URL + "#datum-auxiliary-type)";

	/**
	 * The form of an event date in a request, in Markdown, to follow "date".
	 */
	public static final String EVENT_DATE_FORM = """
			in `yyyy-MM-dd HH:mm:ss.SSS'Z'` form in the UTC time zone. The seconds and the `Z` are
			optional, and a `T` can be used in place of the space.""";

	/** The event date description, for a request parameter, in Markdown. */
	public static final String EVENT_DATE = "The event date, " + EVENT_DATE_FORM;

	/** The event date description, for JSON, in Markdown. */
	public static final String EVENT_DATE_JSON = EVENT_DATE
			+ " It can also be a number of milliseconds since the epoch.";

	/** An example event date, for a request parameter. */
	public static final String EVENT_DATE_EXAMPLE = "2026-12-24T02:30:00Z";

	/** The node ID description, in Markdown. */
	public static final String NODE_ID = "The node ID.";

	/** The source ID description, in Markdown. */
	public static final String SOURCE_ID = """
			The source ID. The node must have a datum stream with this exact source ID: a wildcard
			pattern or a stream alias cannot be used.""";

	/** The auxiliary type description, in Markdown. */
	public static final String AUXILIARY_TYPE = "The " + AUXILIARY_TYPE_LINK + ".";

	/** The notes description, in Markdown. */
	public static final String NOTES = "A comment that describes the event.";

	/** The final samples description, in Markdown. */
	public static final String SAMPLES_FINAL = """
			The property values of the datum stream immediately before the event date, such as the last
			reading of a meter that was replaced. Only accumulating properties are saved.""";

	/** The starting samples description, in Markdown. */
	public static final String SAMPLES_START = """
			The property values of the datum stream at the event date, such as the first reading of a new
			meter. Only accumulating properties are saved.""";

	/** The metadata description, in Markdown. */
	public static final String METADATA = """
			[Metadata](""" + ApiDocs.SOLARNET_GLOBAL_OBJECTS_URL + """
			#metadata) for clients to use.""";

	/** A note that a form field holds JSON text, in Markdown. */
	public static final String JSON_TEXT_NOTE = " The value is JSON text.";

	/** An example of final samples, as JSON text. */
	public static final String SAMPLES_FINAL_EXAMPLE = "{\"a\":{\"wattHours\":5632000}}";

	/** An example of starting samples, as JSON text. */
	public static final String SAMPLES_START_EXAMPLE = "{\"a\":{\"wattHours\":0}}";

	/** An example of metadata, as JSON text. */
	public static final String METADATA_EXAMPLE = "{\"m\":{\"serial\":\"ABC-123\"}}";

}
