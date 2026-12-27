/* ==================================================================
 * DatumExportTaskFilterResponse.java - 27/12/2026 10:00:00 pm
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

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;

/**
 * The datum an ad hoc export includes.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "DatumExportTaskFilter", description = "The datum to export.")
@JsonPropertyOrder({ "nodeIds", "sourceIds", "aggregation", "aggregationKey", "readingType", "startDate",
		"endDate", "localStartDate", "localEndDate" })
public interface DatumExportTaskFilterResponse extends DatumExportFilterResponse {

	/**
	 * Get the node IDs.
	 *
	 * @return the value
	 */
	@Override
	@Schema(description = """
			The node IDs. If none were given, these are all the nodes the account had when the
			task was submitted.""", example = "[123]")
	Long[] getNodeIds();

	/**
	 * Get the start date.
	 *
	 * @return the value
	 */
	@Schema(description = "The **inclusive** starting date, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-01-01 00:00:00Z")
	String getStartDate();

	/**
	 * Get the end date.
	 *
	 * @return the value
	 */
	@Schema(description = "The **exclusive** ending date, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-02-01 00:00:00Z")
	String getEndDate();

	/**
	 * Get the local start date.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The **inclusive** starting date, in the time zone of each node, if one was given in
			place of a `startDate`.""", example = "2026-01-01 00:00:00")
	String getLocalStartDate();

	/**
	 * Get the local end date.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The **exclusive** ending date, in the time zone of each node, if one was given in
			place of an `endDate`.""", example = "2026-02-01 00:00:00")
	String getLocalEndDate();

}
