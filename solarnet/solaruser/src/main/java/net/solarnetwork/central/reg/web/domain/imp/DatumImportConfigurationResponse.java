/* ==================================================================
 * DatumImportConfigurationResponse.java - 29/12/2026 7:30:00 am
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
 * The configuration of a datum import job.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "DatumImportConfiguration", description = "The configuration of an import.")
@JsonPropertyOrder({ "name", "stage", "batchSize", "inputConfiguration" })
public interface DatumImportConfigurationResponse {

	/**
	 * Get the name.
	 *
	 * @return the value
	 */
	@Schema(description = ImportApiDocs.NAME, example = "Meter history")
	String getName();

	/**
	 * Get the stage flag.
	 *
	 * @return the value
	 */
	@Schema(description = "`true` if the job was asked to be staged.", example = "true")
	boolean getStage();

	/**
	 * Get the batch size.
	 *
	 * @return the value
	 */
	@Schema(description = ImportApiDocs.BATCH_SIZE, example = "1000")
	Integer getBatchSize();

	/**
	 * Get the input format configuration.
	 *
	 * @return the value
	 */
	@Schema(description = "How to read the data to import.")
	DatumImportFormatConfigurationResponse getInputConfiguration();

}
