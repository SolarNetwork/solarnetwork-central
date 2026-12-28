/* ==================================================================
 * DatumImportSubmitInput.java - 29/12/2026 7:30:00 am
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

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * The parts of a request that submits a datum import job.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "DatumImportSubmitInput", description = "An import to submit, as two parts.")
@JsonPropertyOrder({ "config", "data" })
public interface DatumImportSubmitInput {

	/**
	 * Get the configuration.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The configuration of the import, as a part with the `application/json` content type.""",
			requiredMode = Schema.RequiredMode.REQUIRED)
	DatumImportConfigurationInput getConfig();

	/**
	 * Get the data.
	 *
	 * @return the value
	 */
	@Schema(description = "The data to import, as a file. " + ImportApiDocs.DATA_NOTE + " " + """
			The part must have a file name, and is required even if the input format does not read a
			file: use an empty file then.""", type = "string", format = "binary",
			requiredMode = Schema.RequiredMode.REQUIRED)
	String getData();

}
