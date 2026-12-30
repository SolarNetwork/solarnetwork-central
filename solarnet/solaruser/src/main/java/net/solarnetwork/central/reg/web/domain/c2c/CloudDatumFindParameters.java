/* ==================================================================
 * CloudDatumFindParameters.java - 31/12/2026 8:00:00 am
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

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.web.domain.ApiDocs;

/**
 * Cloud datum search criteria.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "CloudDatumFindParameters", description = "Cloud datum search criteria.")
@JsonPropertyOrder({ "startDate", "endDate" })
public interface CloudDatumFindParameters {

	/**
	 * Get the start date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date to list datum from, inclusive, " + ApiDocs.DATE_FORMS
			+ ", in the UTC time zone.", example = "2026-12-31T00:00")
	String getStartDate();

	/**
	 * Get the end date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date to list datum up to, exclusive, " + ApiDocs.DATE_FORMS
			+ ", in the UTC time zone.", example = "2026-12-31T12:00")
	String getEndDate();

}
