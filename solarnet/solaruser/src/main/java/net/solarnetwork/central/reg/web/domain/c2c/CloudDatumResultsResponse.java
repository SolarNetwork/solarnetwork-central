/* ==================================================================
 * CloudDatumResultsResponse.java - 31/12/2026 8:00:00 am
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

package net.solarnetwork.central.reg.web.domain.c2c;

import java.util.List;
import java.util.Map;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * The datum of a cloud datum stream for a range of dates.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "CloudDatumResults",
		description = "The datum of a cloud datum stream for a range of dates.")
@JsonPropertyOrder({ "returnedResultCount", "usedQueryFilter", "nextQueryFilter", "results",
		"auxiliary" })
public interface CloudDatumResultsResponse {

	/**
	 * Get the returned result count.
	 *
	 * @return the value
	 */
	@Schema(description = "The number of datum in `results`.", example = "2")
	Integer getReturnedResultCount();

	/**
	 * Get the used query filter.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The query parameters that were used. The dates can differ from the ones given, as some
			cloud services limit them.""",
			example = "{\"startDate\":\"2026-12-31 00:00:00Z\",\"endDate\":\"2026-12-31 12:00:00Z\"}")
	Map<String, Object> getUsedQueryFilter();

	/**
	 * Get the next query filter.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The query parameters to get the next part of the datum with, if the cloud service only
			gives a part of the range at once.""",
			example = "{\"startDate\":\"2026-12-31 12:00:00Z\",\"endDate\":\"2027-01-01 00:00:00Z\"}")
	Map<String, Object> getNextQueryFilter();

	/**
	 * Get the results.
	 *
	 * @return the value
	 */
	@Schema(description = "The datum.")
	List<CloudDatumResponse> getResults();

	/**
	 * Get the auxiliary.
	 *
	 * @return the value
	 */
	@Schema(description = """
			Notes that validations made about the datum, if there are any, such as gaps in the data.
			Poll and rake tasks save them as `Mark` auxiliary records.""")
	List<CloudDatumAuxiliaryResponse> getAuxiliary();

}
