/* ==================================================================
 * PropertyNamesParameters.java - 16/12/2026 6:10:21 pm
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

package net.solarnetwork.central.web.domain;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Datum property name query parameters.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
public interface PropertyNamesParameters {

	/**
	 * Get the property name.
	 *
	 * @return the property name
	 */
	@Schema(description = "A single property name to limit the output to. See `propertyNames`.")
	String getPropertyName();

	/**
	 * Get the property names.
	 *
	 * @return the property names
	 */
	@Schema(description = """
			A list of property names to limit the output to. This can be used to reduce the amount
			of data returned if you only need some of the available properties. If not provided,
			all available properties are returned.""" + " " + ApiDocs.LIST_FORMS)
	String[] getPropertyNames();

}
