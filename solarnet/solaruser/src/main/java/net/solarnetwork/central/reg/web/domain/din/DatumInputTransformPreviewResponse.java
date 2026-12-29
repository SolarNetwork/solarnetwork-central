/* ==================================================================
 * DatumInputTransformPreviewResponse.java - 30/12/2026 1:30:00 pm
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

package net.solarnetwork.central.reg.web.domain.din;

import java.util.List;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * The result of a preview of a datum input transform.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "DatumInputTransformPreview", description = "The result of a preview of a transform.")
@JsonPropertyOrder({ "datum", "transformOutput", "message" })
public interface DatumInputTransformPreviewResponse {

	/**
	 * Get the datum.
	 *
	 * @return the value
	 */
	@Schema(description = "The datum that the data was converted to. Left out if the conversion failed.")
	List<DatumInputPreviewDatumResponse> getDatum();

	/**
	 * Get the transform output.
	 *
	 * @return the value
	 */
	@Schema(description = "The output of the transform, before it was converted to datum. For the XSLT "
			+ "service it is the JSON that the stylesheet made.")
	String getTransformOutput();

	/**
	 * Get the message.
	 *
	 * @return the value
	 */
	@Schema(description = "What went wrong, if the conversion failed.",
			example = "Error executing XSLT transform. Invalid JSON input on line 1: Property name must be a string literal (found <eof>")
	String getMessage();

}
