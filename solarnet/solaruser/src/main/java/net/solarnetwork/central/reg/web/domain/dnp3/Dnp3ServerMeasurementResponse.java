/* ==================================================================
 * Dnp3ServerMeasurementResponse.java - 1/01/2027 5:30:00 pm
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

import java.math.BigDecimal;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.dnp3.domain.MeasurementType;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;

/**
 * A DNP3 server measurement.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "Dnp3ServerMeasurement", description = "A data point of a server that clients can read.")
@JsonPropertyOrder({ "userId", "serverId", "index", "created", "modified", "enabled", "nodeId",
		"sourceId", "property", "type", "multiplier", "offset", "scale" })
public interface Dnp3ServerMeasurementResponse {

	/**
	 * Get the user ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the account that owns the measurement.", example = "123")
	Long getUserId();

	/**
	 * Get the server ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the server.", example = "1")
	Long getServerId();

	/**
	 * Get the index.
	 *
	 * @return the value
	 */
	@Schema(description = "The index of the measurement, which sorts the measurements of a server.",
			example = "0")
	Integer getIndex();

	/**
	 * Get the creation date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the measurement was created, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2027-01-01 01:30:00.123456Z")
	String getCreated();

	/**
	 * Get the modification date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the measurement was last saved, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2027-01-01 01:30:00.123456Z")
	String getModified();

	/**
	 * Get the enabled flag.
	 *
	 * @return the value
	 */
	@Schema(description = "`true` if the server has a data point for the measurement.")
	Boolean getEnabled();

	/**
	 * Get the node ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The node of the datum stream that the value comes from.", example = "123")
	Long getNodeId();

	/**
	 * Get the source ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The source of the datum stream that the value comes from.",
			example = "/power/1")
	String getSourceId();

	/**
	 * Get the property name.
	 *
	 * @return the value
	 */
	@Schema(description = "The property of the datum that the value comes from.", example = "watts")
	String getProperty();

	/**
	 * Get the type.
	 *
	 * @return the value
	 */
	@Schema(description = "The DNP3 type of the data point.", example = "AnalogInput")
	MeasurementType getType();

	/**
	 * Get the multiplier.
	 *
	 * @return the value
	 */
	@Schema(description = "A number that a numeric value is multiplied by, for DNP3.", example = "0.001")
	BigDecimal getMultiplier();

	/**
	 * Get the offset.
	 *
	 * @return the value
	 */
	@Schema(description = "A number that is added to a numeric value, after the `multiplier`, for DNP3.",
			example = "0")
	BigDecimal getOffset();

	/**
	 * Get the scale.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The most decimal places that a numeric value is rounded to, after the `multiplier` and
			`offset`, for DNP3. Without one, or with a negative one, the value is not rounded.""",
			example = "3")
	Integer getScale();

}
