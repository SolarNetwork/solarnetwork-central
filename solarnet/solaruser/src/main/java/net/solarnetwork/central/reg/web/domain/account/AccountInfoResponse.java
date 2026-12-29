/* ==================================================================
 * AccountInfoResponse.java - 29/12/2026 7:10:00 pm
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

import java.util.List;
import java.util.Set;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.user.account.domain.SnFeatureEntitlement;

/**
 * A billing account with its entitlements and linked accounts.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "AccountInfo", description = "A billing account.")
@JsonPropertyOrder({ "systemKey", "account", "entitlements", "parentAccount", "childAccounts" })
public interface AccountInfoResponse {

	/**
	 * Get the billing system key.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The key of the billing system that holds the account, which defines the properties of
			the `account` object. All accounts are in `snf`, the billing system of the SolarNetwork
			Foundation.""", example = "snf")
	String getSystemKey();

	/**
	 * Get the account.
	 *
	 * @return the value
	 */
	@Schema(description = "The account details.")
	SnfAccountResponse getAccount();

	/**
	 * Get the entitlements.
	 *
	 * @return the value
	 */
	@Schema(description = "The features the account can use.", example = "[\"OCPP\"]")
	Set<SnFeatureEntitlement> getEntitlements();

	/**
	 * Get the parent account.
	 *
	 * @return the value
	 */
	@Schema(description = "The account that receives and pays the invoices of this one. Left out if there is none.")
	LinkedAccountResponse getParentAccount();

	/**
	 * Get the child accounts.
	 *
	 * @return the value
	 */
	@Schema(description = "The accounts whose invoices this one receives and pays. Left out if there are none.")
	List<LinkedAccountResponse> getChildAccounts();

}
