/* ==================================================================
 * AccountController.java - 27 Sept 2026 7:54:26 am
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

package net.solarnetwork.central.reg.web.api.v1;

import static net.solarnetwork.central.security.SecurityUtils.getCurrentActorUserId;
import static net.solarnetwork.domain.Result.success;
import java.util.Collection;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import io.swagger.v3.oas.annotations.ExternalDocumentation;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;
import net.solarnetwork.central.reg.web.domain.account.AccountApiExamples;
import net.solarnetwork.central.user.account.biz.UserAccountBiz;
import net.solarnetwork.central.user.account.domain.SnAccountCreationInput;
import net.solarnetwork.central.user.account.domain.SnAccountInfo;
import net.solarnetwork.central.user.account.domain.SnAccountLinkInput;
import net.solarnetwork.central.user.account.domain.SnLinkedAccountInfo;
import net.solarnetwork.central.web.GlobalExceptionRestController;
import net.solarnetwork.domain.Result;

/**
 * Web service API for billing account management.
 *
 * @author matt
 * @version 1.2
 */
@RestController("v1AccountController")
@RequestMapping(value = { "/u/sec/account", "/api/v1/sec/user/account" })
@GlobalExceptionRestController
// @formatter:off
@Tag(name = "account", description = """
		Methods to manage the billing account of a user, which subscribes the user to SolarNetwork
		invoicing. It holds the billing address, the currency and language of invoices, and the
		optional features that the user can use. Accounts can be linked, so that one of them receives
		and pays the invoices of the others.""",
		externalDocs = @ExternalDocumentation(description = "SolarUser Account API",
				url = UserApiDocs.ACCOUNT_API_URL))
// @formatter:on
public class AccountController {

	private final @Nullable UserAccountBiz userAccountBiz;

	/**
	 * Constructor.
	 *
	 * @param userAccountBiz
	 *        the user account biz
	 */
	public AccountController(@Autowired(required = false) @Nullable UserAccountBiz userAccountBiz) {
		super();
		this.userAccountBiz = userAccountBiz;
	}

	/**
	 * Get the {@link userAccountBiz}.
	 *
	 * @return the service; never {@code null}
	 * @throws UnsupportedOperationException
	 *         if the service is not available
	 */
	private UserAccountBiz biz() {
		if ( userAccountBiz == null ) {
			throw new UnsupportedOperationException("UserAccountBiz service not available.");
		}
		return userAccountBiz;
	}

	/**
	 * Update account details.
	 *
	 * @param input
	 *        the input
	 * @return the result
	 */
	// @formatter:off
	@Operation(operationId = "accountUpdate",
			summary = "Update the account",
			description = """
					Update the billing account. The request **replaces** all the details of the account and
					its entitlements, so send a complete object. A user without an account gets a `403`
					response with a `REGISTRATION_NOT_CONFIRMED` message.

					The accounts linked to this one stay linked. Linked accounts must have the same currency: if
					they differ then no invoices are made for them, until that is corrected.

					""" + UserApiDocs.UNRESTRICTED_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "Account update",
					url = UserApiDocs.ACCOUNT_API_URL + "#account-update"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "account", summary = "Account",
							value = AccountApiExamples.ACCOUNT_INPUT)))
	@ApiResponse(responseCode = "200", description = "The updated account.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "account", summary = "Account",
					value = AccountApiExamples.ACCOUNT)))
	// @formatter:on
	@RequestMapping(value = { "", "/" }, method = RequestMethod.POST)
	public Result<SnAccountInfo> updateAccount(@Valid @RequestBody SnAccountCreationInput input) {
		final UserAccountBiz biz = biz();
		return success(biz.updateAccount(getCurrentActorUserId(), input));
	}

	/**
	 * Get the active user's account.
	 *
	 * @return the account
	 */
	// @formatter:off
	@Operation(operationId = "accountView",
			summary = "View the account",
			description = """
					View the billing account. A user without an account gets a `403` response with a
					`REGISTRATION_NOT_CONFIRMED` message.""",
			externalDocs = @ExternalDocumentation(description = "Account view",
					url = UserApiDocs.ACCOUNT_API_URL + "#account-view"))
	@ApiResponse(responseCode = "200", description = "The account.",
			useReturnTypeSchema = true,
			content = @Content(examples = {
					@ExampleObject(name = "account", summary = "Account",
							value = AccountApiExamples.ACCOUNT),
					@ExampleObject(name = "parent", summary = "Account with a child account",
							value = AccountApiExamples.ACCOUNT_WITH_CHILD) }))
	// @formatter:on
	@RequestMapping(value = "/view", method = RequestMethod.GET)
	public Result<SnAccountInfo> viewAccount() {
		final UserAccountBiz biz = biz();
		return success(biz.getAccountForUser(getCurrentActorUserId()));
	}

	/**
	 * Link a child account to the active user's account.
	 *
	 * @param input
	 *        the child account credentials
	 * @return the child account
	 * @since 1.1
	 */
	// @formatter:off
	@Operation(operationId = "accountLink",
			summary = "Link a child account",
			description = """
					Link another account to this one as its child, to consolidate their invoices. This account
					then receives and pays the invoices of the other one. The email and password of the other
					account are required.

					The response is a `422`, with the reason in its `message`, if the email or password is not
					valid, or the accounts can not be linked:

					 * Both must have a billing account, with the same currency.
					 * This account must not be the child of another account.
					 * The other account must not have child accounts, nor be the child of a different account.

					Linking an account that is already a child of this one changes nothing.

					""" + UserApiDocs.UNRESTRICTED_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "SolarUser Account API",
					url = UserApiDocs.ACCOUNT_API_URL))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
			content = @Content(mediaType = MediaType.APPLICATION_FORM_URLENCODED_VALUE,
					schema = @Schema(implementation = SnAccountLinkInput.class)))
	@ApiResponse(responseCode = "200", description = "The child account.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "linked", summary = "Linked account",
					value = AccountApiExamples.LINKED_ACCOUNT)))
	// @formatter:on
	@RequestMapping(value = "/link", method = RequestMethod.POST)
	public Result<SnLinkedAccountInfo> linkAccount(
			@Parameter(hidden = true) @Valid SnAccountLinkInput input) {
		final UserAccountBiz biz = biz();
		return success(biz.linkAccount(getCurrentActorUserId(), input));
	}

	/**
	 * Unlink a child account from the active user's account.
	 *
	 * @param userId
	 *        the ID of the child account user
	 * @return the child accounts still linked
	 * @since 1.1
	 */
	// @formatter:off
	@Operation(operationId = "accountUnlink",
			summary = "Unlink a child account",
			description = """
					Unlink a child account from this one, so that it receives its own invoices again. A user ID
					that is not linked is ignored. Only the parent account can unlink its child accounts.

					""" + UserApiDocs.UNRESTRICTED_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "SolarUser Account API",
					url = UserApiDocs.ACCOUNT_API_URL))
	@ApiResponse(responseCode = "200", description = "The child accounts that are still linked.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "linked", summary = "Linked accounts",
					value = AccountApiExamples.LINKED_ACCOUNTS)))
	// @formatter:on
	@RequestMapping(value = "/unlink", method = RequestMethod.POST)
	public Result<Collection<SnLinkedAccountInfo>> unlinkAccount(
			@Parameter(description = "The user ID of the child account.",
					example = "124") @RequestParam("userId") Long userId) {
		final UserAccountBiz biz = biz();
		return success(biz.unlinkAccount(getCurrentActorUserId(), userId));
	}

}
