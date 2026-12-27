/* ==================================================================
 * DatumExportDataConfigurationResponse.java - 27/12/2026 10:00:00 pm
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
 * A choice of the datum to export.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "DatumExportDataConfiguration", description = "A choice of the datum to export.")
@JsonPropertyOrder({ "id", "created", "userId", "name", "serviceIdentifier", "datumFilter", "tokenId" })
public interface DatumExportDataConfigurationResponse {

	/**
	 * Get the data configuration ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The data configuration ID.", example = ExportApiDocs.DATA_ID_EXAMPLE)
	Long getId();

	/**
	 * Get the creation date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the configuration was created, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-27 02:30:00.692667Z")
	String getCreated();

	/**
	 * Get the user ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the account that owns the configuration.", example = "42")
	Long getUserId();

	/**
	 * Get the name.
	 *
	 * @return the value
	 */
	@Schema(description = "The name of the data configuration.", example = "Meters")
	String getName();

	/**
	 * Get the service identifier.
	 *
	 * @return the value
	 */
	@Schema(description = ExportApiDocs.DATA_SERVICE_IDENTIFIER, example = ExportApiDocs.DATA_SERVICE_ID)
	String getServiceIdentifier();

	/**
	 * Get the datum filter.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The datum to export. Left out if the configuration was saved without a filter, and
			then all the datum of the account are exported.""")
	DatumExportFilterResponse getDatumFilter();

	/**
	 * Get the token ID.
	 *
	 * @return the value
	 */
	@Schema(description = ExportApiDocs.TOKEN_ID, example = ExportApiDocs.TOKEN_ID_EXAMPLE)
	String getTokenId();

}
