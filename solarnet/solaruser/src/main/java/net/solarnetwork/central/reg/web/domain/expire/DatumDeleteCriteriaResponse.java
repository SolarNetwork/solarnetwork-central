/* ==================================================================
 * DatumDeleteCriteriaResponse.java - 27/12/2026 8:20:00 am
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

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * The criteria of a datum delete job.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "DatumDeleteCriteria", description = "The criteria of the datum a job deletes.")
@JsonPropertyOrder({ "nodeIds", "sourceIds", "localStartDate", "localEndDate" })
public interface DatumDeleteCriteriaResponse {

	/**
	 * Get the node IDs.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The node IDs. If none were given, these are all the nodes the account had when the job was
			submitted.""", example = "[123,234]")
	Long[] getNodeIds();

	/**
	 * Get the source IDs.
	 *
	 * @return the value
	 */
	@Schema(description = "The source IDs and wildcard patterns. Left out if none were given.",
			example = "[\"/power/1\",\"/power/2\"]")
	String[] getSourceIds();

	/**
	 * Get the local start date.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The **inclusive** starting date, in `yyyy-MM-dd HH:mm:ss` form, in the time zone of each node.""",
			example = "2026-01-01 00:00:00")
	String getLocalStartDate();

	/**
	 * Get the local end date.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The **exclusive** ending date, in `yyyy-MM-dd HH:mm:ss` form, in the time zone of each node.""",
			example = "2026-02-01 00:00:00")
	String getLocalEndDate();

}
