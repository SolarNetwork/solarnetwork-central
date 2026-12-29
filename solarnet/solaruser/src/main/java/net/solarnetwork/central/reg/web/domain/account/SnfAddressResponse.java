/* ==================================================================
 * SnfAddressResponse.java - 29/12/2026 7:10:00 pm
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

package net.solarnetwork.central.reg.web.domain.account;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;

/**
 * A billing address in the SolarNetwork Foundation billing system.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "SnfAddress", description = """
		A billing address in the `snf` billing system. An address never changes: when an account is
		updated with a different address, that is saved as a new one with its own `addressId`.""")
@JsonPropertyOrder({ "userId", "addressId", "created", "name", "email", "street", "locality",
		"stateOrProvince", "region", "country", "postalCode", "timeZoneId" })
public interface SnfAddressResponse {

	/**
	 * Get the user ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the user the address belongs to.", example = "123")
	Long getUserId();

	/**
	 * Get the address ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the address.", example = "789")
	Long getAddressId();

	/**
	 * Get the creation date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the address was saved, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-29 02:17:42.198043Z")
	String getCreated();

	/**
	 * Get the name.
	 *
	 * @return the value
	 */
	@Schema(description = "The name that invoices are addressed to.", example = "Tester Dude")
	String getName();

	/**
	 * Get the email address.
	 *
	 * @return the value
	 */
	@Schema(description = "The email address that invoices are sent to.",
			example = "billing@example.com")
	String getEmail();

	/**
	 * Get the street address lines.
	 *
	 * @return the value
	 */
	@Schema(description = "The lines of the street address.",
			example = "[\"Level 1\", \"123 Main Street\"]")
	String[] getStreet();

	/**
	 * Get the locality.
	 *
	 * @return the value
	 */
	@Schema(description = "The city or town. Left out if there is none.", example = "Wellington")
	String getLocality();

	/**
	 * Get the state or province.
	 *
	 * @return the value
	 */
	@Schema(description = "The state or province. Left out if there is none.", example = "Wellington")
	String getStateOrProvince();

	/**
	 * Get the region.
	 *
	 * @return the value
	 */
	@Schema(description = "The region. Left out if there is none.", example = "Wellington")
	String getRegion();

	/**
	 * Get the country.
	 *
	 * @return the value
	 */
	@Schema(description = "The country, as an ISO 3166-1 alpha-2 country code.", example = "NZ")
	String getCountry();

	/**
	 * Get the postal code.
	 *
	 * @return the value
	 */
	@Schema(description = "The postal code. Left out if there is none.", example = "6011")
	String getPostalCode();

	/**
	 * Get the time zone ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The time zone that the months of invoices are in.",
			example = "Pacific/Auckland")
	String getTimeZoneId();

}
