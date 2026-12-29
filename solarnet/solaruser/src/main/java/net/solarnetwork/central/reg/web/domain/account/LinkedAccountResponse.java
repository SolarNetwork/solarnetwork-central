/* ==================================================================
 * LinkedAccountResponse.java - 29/12/2026 7:10:00 pm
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

/**
 * An account linked to another account.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "LinkedAccount",
		description = "An account linked to another account, so that their invoices are consolidated.")
@JsonPropertyOrder({ "userId", "name", "email" })
public interface LinkedAccountResponse {

	/**
	 * Get the user ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the user the account belongs to.", example = "124")
	Long getUserId();

	/**
	 * Get the name.
	 *
	 * @return the value
	 */
	@Schema(description = "The name of the user.", example = "Branch Office")
	String getName();

	/**
	 * Get the email address.
	 *
	 * @return the value
	 */
	@Schema(description = "The email address the user logs in with.", example = "branch@example.com")
	String getEmail();

}
