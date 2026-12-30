/* ==================================================================
 * CloudDatumStreamPropertyResponse.java - 31/12/2026 8:00:00 am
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
import net.solarnetwork.central.reg.web.domain.UserApiDocs;

/**
 * A cloud datum stream mapping property.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "CloudDatumStreamProperty",
		description = "A mapping of a cloud data value to a datum property.")
@JsonPropertyOrder({ "userId", "datumStreamMappingId", "index", "created", "modified", "enabled",
		"propertyType", "propertyName", "valueType", "valueReference", "multiplier", "scale" })
public interface CloudDatumStreamPropertyResponse {

	/**
	 * Get the user ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the account that owns the property.", example = "123")
	Long getUserId();

	/**
	 * Get the datum stream mapping ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the datum stream mapping the property is of.", example = "1")
	Long getDatumStreamMappingId();

	/**
	 * Get the index.
	 *
	 * @return the value
	 */
	@Schema(description = "The position of the property in the mapping.", example = "0")
	Integer getIndex();

	/**
	 * Get the creation date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the property was created, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-31 01:30:00.123456Z")
	String getCreated();

	/**
	 * Get the modification date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the property was last saved, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-31 01:30:00.123456Z")
	String getModified();

	/**
	 * Get the enabled flag.
	 *
	 * @return the value
	 */
	@Schema(description = "`true` if the property is enabled.")
	Boolean getEnabled();

	/**
	 * Get the property type.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The type of the datum property: `i` (instantaneous), `a` (accumulating), `s` (status),
			or `t` (tag).""", allowableValues = { "i", "a", "s", "t" }, example = "i")
	String getPropertyType();

	/**
	 * Get the property name.
	 *
	 * @return the value
	 */
	@Schema(description = "The name of the datum property.", example = "watts")
	String getPropertyName();

	/**
	 * Get the value type.
	 *
	 * @return the value
	 */
	@Schema(description = """
			What `valueReference` is: `r` for a reference to a cloud data value, or `s` for an
			expression.""", allowableValues = { "r", "s" }, example = "r")
	String getValueType();

	/**
	 * Get the value reference.
	 *
	 * @return the value
	 */
	@Schema(description = "The reference to a cloud data value, or the expression.",
			example = "/{siteId}/{componentId}/W/W_avg")
	String getValueReference();

	/**
	 * Get the multiplier.
	 *
	 * @return the value
	 */
	@Schema(description = "The number the values are multiplied with, if there is one.",
			example = "0.001")
	Number getMultiplier();

	/**
	 * Get the scale.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The number of decimal places the values are rounded to, if they are.""", example = "3")
	Integer getScale();

}
