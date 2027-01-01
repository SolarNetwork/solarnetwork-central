/* ==================================================================
 * Dnp3ServerControlResponse.java - 1/01/2027 5:30:00 pm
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
import net.solarnetwork.central.dnp3.domain.ControlType;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;

/**
 * A DNP3 server control.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "Dnp3ServerControl",
		description = "A data point of a server that clients can read, and operate.")
@JsonPropertyOrder({ "userId", "serverId", "index", "created", "modified", "enabled", "nodeId",
		"controlId", "property", "type", "multiplier", "offset", "scale" })
public interface Dnp3ServerControlResponse {

	/**
	 * Get the user ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the account that owns the control.", example = "123")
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
	@Schema(description = "The index of the control, which sorts the controls of a server.",
			example = "0")
	Integer getIndex();

	/**
	 * Get the creation date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the control was created, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2027-01-01 01:30:00.123456Z")
	String getCreated();

	/**
	 * Get the modification date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the control was last saved, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2027-01-01 01:30:00.123456Z")
	String getModified();

	/**
	 * Get the enabled flag.
	 *
	 * @return the value
	 */
	@Schema(description = "`true` if the server has a data point for the control.")
	Boolean getEnabled();

	/**
	 * Get the node ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The node of the datum stream that the value comes from.", example = "123")
	Long getNodeId();

	/**
	 * Get the control ID.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The control to operate, which is also the source of the datum stream that the value comes
			from.""", example = "switch/1")
	String getControlId();

	/**
	 * Get the property name.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The property of the datum that the value comes from. Without one it is `val`, or else `value`,
			or else the first status property of the datum.""",
			example = "val")
	String getProperty();

	/**
	 * Get the type.
	 *
	 * @return the value
	 */
	@Schema(description = "The DNP3 type of the data point.", example = "Binary")
	ControlType getType();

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
