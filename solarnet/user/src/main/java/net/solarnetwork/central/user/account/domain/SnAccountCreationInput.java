/* ==================================================================
 * SnAccountCreationInput.java - 26 Sept 2026 6:52:59 pm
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

package net.solarnetwork.central.user.account.domain;

import java.io.Serial;
import java.io.Serializable;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import net.solarnetwork.central.web.domain.ApiDocs;

/**
 * DTO for account and address configuration.
 *
 * @author matt
 * @version 1.2
 */
@SuppressWarnings("MultipleNullnessAnnotations")
@Schema(name = "AccountInput", description = "The details of a billing account to save.")
@JsonPropertyOrder({ "systemKey", "account", "address", "requestedEntitlements", "parentAccount" })
public class SnAccountCreationInput implements Serializable {

	@Serial
	private static final long serialVersionUID = -8617384371765834188L;

	@Schema(description = """
			The key of the billing system to create the account in. The default system is used without
			it. It is ignored when updating an account.""", example = "snf")
	private @Nullable String systemKey;

	@Schema(description = "The currency and language of invoices.")
	@Valid
	@NotNull
	private @Nullable SnAccountInput account;

	@Schema(description = "The billing address.")
	@Valid
	@NotNull
	private @Nullable SnAddressInput address;

	@Schema(description = """
			The [features](""" + ApiDocs.WIKI_URL + """
			SolarUser-Account-API#feature-entitlement) the account can use. This **replaces** all the
			features granted before, so any that is not listed is revoked, and without a list all of
			them are.""", example = "[\"OCPP\"]")
	private @Nullable Set<SnFeatureEntitlement> requestedEntitlements;

	@Schema(description = """
			The email and password of another account, to link this account to as its child. The other
			account then receives and pays the invoices of this one. It is ignored without a
			`username`.""")
	private @Nullable SnAccountLinkInput parentAccount;

	/**
	 * Constructor.
	 */
	public SnAccountCreationInput() {
		super();
	}

	/**
	 * Get the system key.
	 *
	 * @return the system key, or {@code null} to use the default billing system
	 */
	public final @Nullable String getSystemKey() {
		return systemKey;
	}

	/**
	 * Set the system key.
	 *
	 * @param systemKey
	 *        the system key to set, or {@code null} to use the default billing
	 *        system
	 */
	public final void setSystemKey(@Nullable String systemKey) {
		this.systemKey = systemKey;
	}

	/**
	 * Get the account.
	 *
	 * @return the account
	 */
	public final @Nullable SnAccountInput getAccount() {
		return account;
	}

	/**
	 * Set the account.
	 *
	 * @param account
	 *        the account to set
	 */
	public final void setAccount(@Nullable SnAccountInput account) {
		this.account = account;
	}

	/**
	 * Get the address.
	 *
	 * @return the address
	 */
	public final @Nullable SnAddressInput getAddress() {
		return address;
	}

	/**
	 * Set the address.
	 *
	 * @param address
	 *        the address to set
	 */
	public final void setAddress(@Nullable SnAddressInput address) {
		this.address = address;
	}

	/**
	 * Get the requested feature entitlements.
	 *
	 * @return the entitlements
	 */
	public final @Nullable Set<SnFeatureEntitlement> getRequestedEntitlements() {
		return requestedEntitlements;
	}

	/**
	 * Set the requested feature entitlements.
	 *
	 * @param requestedEntitlements
	 *        the entitlements to set
	 */
	public final void setRequestedEntitlements(
			@Nullable Set<SnFeatureEntitlement> requestedEntitlements) {
		this.requestedEntitlements = requestedEntitlements;
	}

	/**
	 * Get the parentAccount billing configuration.
	 *
	 * @return the parentAccount billing configuration
	 * @since 1.1
	 */
	public final @Nullable SnAccountLinkInput getParentAccount() {
		return parentAccount;
	}

	/**
	 * Set the parentAccount billing configuration.
	 *
	 * <p>
	 * Only valid for linking as a child, to a parent account.
	 * </p>
	 *
	 * @param parentAccount
	 *        the parentAccount billing configuration to set
	 * @since 1.1
	 */
	public final void setParentAccount(@Nullable SnAccountLinkInput parentAccount) {
		this.parentAccount = parentAccount;
	}

}
