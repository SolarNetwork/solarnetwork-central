/* ==================================================================
 * SnfAccountResponse.java - 29/12/2026 7:10:00 pm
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
 * A billing account in the SolarNetwork Foundation billing system.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "SnfAccount", description = "The details of an account in the `snf` billing system.")
@JsonPropertyOrder({ "userId", "accountId", "created", "currencyCode", "locale", "address" })
public interface SnfAccountResponse {

	/**
	 * Get the user ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the user the account belongs to.", example = "123")
	Long getUserId();

	/**
	 * Get the account ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the account.", example = "456")
	Long getAccountId();

	/**
	 * Get the creation date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the account was registered, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-12-29 02:17:42.221539Z")
	String getCreated();

	/**
	 * Get the currency code.
	 *
	 * @return the value
	 */
	@Schema(description = "The currency of invoices, as an ISO 4217 currency code.", example = "NZD")
	String getCurrencyCode();

	/**
	 * Get the locale.
	 *
	 * @return the value
	 */
	@Schema(description = "The language and region of invoices, as a BCP 47 language tag.",
			example = "en-NZ")
	String getLocale();

	/**
	 * Get the address.
	 *
	 * @return the value
	 */
	@Schema(description = "The billing address.")
	SnfAddressResponse getAddress();

}
