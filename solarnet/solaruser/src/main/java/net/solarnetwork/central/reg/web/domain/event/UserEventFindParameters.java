/* ==================================================================
 * UserEventFindParameters.java - 29/12/2026 1:10:00 pm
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

package net.solarnetwork.central.reg.web.domain.event;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;
import net.solarnetwork.central.web.domain.ApiDocs;
import net.solarnetwork.central.web.domain.DateRangeParameters;
import net.solarnetwork.central.web.domain.PagingParameters;

/**
 * User event search criteria.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "UserEventFindParameters", description = "User event search criteria.")
@JsonPropertyOrder({ "startDate", "endDate", "tag", "tags", "searchFilter", "max", "offset" })
public interface UserEventFindParameters extends DateRangeParameters, PagingParameters {

	/** The accepted date forms, in Markdown. */
	String DATE_FORMS = "in `YYYY-MM-dd` or `YYYY-MM-ddTHH:mm:ss.SSS` form in the UTC time zone, "
			+ "where the seconds and milliseconds are optional";

	@Override
	@Schema(description = "The **inclusive** start of the dates to match, " + DATE_FORMS + ".",
			requiredMode = Schema.RequiredMode.REQUIRED, example = "2026-12-01")
	String getStartDate();

	@Override
	@Schema(description = "The **exclusive** end of the dates to match, " + DATE_FORMS + ".",
			requiredMode = Schema.RequiredMode.REQUIRED, example = "2026-12-02")
	String getEndDate();

	/**
	 * Get the tag.
	 *
	 * @return the value
	 */
	@Schema(description = "A tag that events must have.")
	String getTag();

	/**
	 * Get the tags.
	 *
	 * @return the value
	 */
	@Schema(description = "A list of tags that events must have, **all** of them, in any order. "
			+ "This takes precedence over `tag`. " + ApiDocs.LIST_FORMS)
	String[] getTags();

	/**
	 * Get the search filter.
	 *
	 * @return the value
	 */
	@Schema(description = """
			A filter to match the `data` of events, such as `(&(cp=1234ZY)(status>1))`. It has the
			form of a [metadata filter](""" + ApiDocs.SOLARNET_GLOBAL_OBJECTS_URL + """
			#metadata-filter), with `.` between the names of a key path. See [search filter]("""
			+ UserApiDocs.USER_API_URL + """
					#user-app-event-list-search-filter) for examples. Events without `data` never match.

					A value that looks like a number matches numbers only. To match text put it in double
					quotes, such as `(code="5")`.

					""" + ApiDocs.METADATA_FILTER_NOTE)
	String getSearchFilter();

	@Override
	@Schema(description = """
			A positive integer for the maximum number of events to return. All matching events are
			returned without it.""", minimum = "1")
	Integer getMax();

}
