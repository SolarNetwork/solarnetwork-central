/* ==================================================================
 * DatumExportAdhocFilterInput.java - 27/12/2026 10:00:00 pm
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
@Schema(name = "DatumExportAdhocFilterInput", description = """
		The datum to export. A date range is required, with either both `startDate` and
		`endDate`, or both `localStartDate` and `localEndDate`. Virtual node and source IDs are not
		supported, and get a `422` response.""")
@JsonPropertyOrder({ "nodeId", "nodeIds", "sourceId", "sourceIds", "aggregation", "aggregationKey",
		"readingType", "startDate", "endDate", "localStartDate", "localEndDate" })
public interface DatumExportAdhocFilterInput extends DatumExportFilterInput {

	/**
	 * Get the start date.
	 *
	 * @return the value
	 */
	@Schema(description = "The **inclusive** starting date of the datum to export, "
			+ ExportApiDocs.DATE_FORM, example = "2026-01-01 00:00")
	String getStartDate();

	/**
	 * Get the end date.
	 *
	 * @return the value
	 */
	@Schema(description = "The **exclusive** ending date of the datum to export, "
			+ ExportApiDocs.DATE_FORM, example = "2026-02-01 00:00")
	String getEndDate();

	/**
	 * Get the local start date.
	 *
	 * @return the value
	 */
	@Schema(description = "The **inclusive** starting date of the datum to export, "
			+ ExportApiDocs.LOCAL_DATE_FORM)
	String getLocalStartDate();

	/**
	 * Get the local end date.
	 *
	 * @return the value
	 */
	@Schema(description = "The **exclusive** ending date of the datum to export, "
			+ ExportApiDocs.LOCAL_DATE_FORM)
	String getLocalEndDate();

}
