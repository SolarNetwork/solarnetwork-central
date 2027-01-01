/* ==================================================================
 * Dnp3ServerDataPointsImportInput.java - 1/01/2027 5:30:00 pm
 *
 * Copyright 2027 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.reg.web.domain.dnp3;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * The parts of a request that imports data points.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "Dnp3ServerDataPointsImportInput",
		description = "The data points of a server to import, as one file.")
@JsonPropertyOrder({ "file" })
public interface Dnp3ServerDataPointsImportInput {

	/**
	 * Get the file.
	 *
	 * @return the value
	 */
	@Schema(description = "A CSV file with the data points, in UTF-8.", type = "string",
			format = "binary", requiredMode = Schema.RequiredMode.REQUIRED)
	String getFile();

}
