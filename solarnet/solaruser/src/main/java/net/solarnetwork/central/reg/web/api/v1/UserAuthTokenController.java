/* ==================================================================
 * UserAuthTokenController.java - 10/10/2016 6:16:41 AM
 *
 * Copyright 2007-2016 SolarNetwork.net Dev Team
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

import static net.solarnetwork.central.security.SecurityUtils.getActorUserId;
import static net.solarnetwork.domain.Result.success;
import static net.solarnetwork.util.ObjectUtils.nonnull;
import java.security.Principal;
import java.util.List;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.ExternalDocumentation;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.Explode;
import io.swagger.v3.oas.annotations.enums.ParameterStyle;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import net.solarnetwork.central.reg.support.UserAuthTokenDeleteSupport;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;
import net.solarnetwork.central.reg.web.domain.token.SecurityTokenApiExamples;
import net.solarnetwork.central.reg.web.domain.token.SecurityTokenFindParameters;
import net.solarnetwork.central.reg.web.domain.token.SecurityTokenInfoInput;
import net.solarnetwork.central.reg.web.domain.token.SecurityTokenStatusInput;
import net.solarnetwork.central.security.SecurityTokenType;
import net.solarnetwork.central.user.biz.UserBiz;
import net.solarnetwork.central.user.dao.BasicUserAuthTokenFilter;
import net.solarnetwork.central.user.domain.GeneratedUserAuthToken;
import net.solarnetwork.central.user.domain.UserAuthToken;
import net.solarnetwork.central.web.GlobalExceptionRestController;
import net.solarnetwork.central.web.domain.ApiDocs;
import net.solarnetwork.central.web.domain.ApiExamples;
import net.solarnetwork.central.web.domain.ResultResponse;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.domain.Result;
import net.solarnetwork.domain.SecurityPolicy;

/**
 * Web service API for {@link UserAuthToken} management.
 *
 * @author matt
 * @version 3.3
 */
@GlobalExceptionRestController
@RestController("v1UserAuthTokenController")
@RequestMapping(value = "/api/v1/sec/user/auth-tokens")
// @formatter:off
@Tag(name = "security-token", description = """
		Methods to manage the security tokens of the account. A token can have a security policy, which
		limits what it can be used for.""",
		externalDocs = @ExternalDocumentation(description = "Security policy",
				url = ApiDocs.SOLARNET_GLOBAL_OBJECTS_URL + "#security-policy"))
// @formatter:on
public class UserAuthTokenController {

	private final UserBiz userBiz;
	private final UserAuthTokenDeleteSupport deleteSupport;

	/**
	 * Constructor.
	 *
	 * @param userBiz
	 *        the user service to use
	 * @param deleteSupport
	 *        the token delete support to use
	 */
	@Autowired
	public UserAuthTokenController(UserBiz userBiz, UserAuthTokenDeleteSupport deleteSupport) {
		super();
		this.userBiz = userBiz;
		this.deleteSupport = deleteSupport;
	}

	/**
	 * Get a list of all available auth tokens for the active user.
	 *
	 * @param principal
	 *        The active user.
	 * @return the tokens
	 */
	// @formatter:off
	@Operation(operationId = "securityTokenList",
			summary = "List security tokens",
			description = "List all the security tokens of the account.",
			externalDocs = @ExternalDocumentation(description = "Security token list",
					url = UserApiDocs.USER_API_URL + "#security-token-list"))
	@ApiResponse(responseCode = "200", description = "The tokens.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "list", summary = "Security tokens",
					value = SecurityTokenApiExamples.TOKEN_LIST)))
	// @formatter:on
	@RequestMapping(value = { "", "/" }, method = RequestMethod.GET)
	public Result<List<UserAuthToken>> listAll(Principal principal) {
		final Long actorUserId = getActorUserId(principal);
		List<UserAuthToken> tokens = userBiz.getAllUserAuthTokens(actorUserId);
		return success(tokens);
	}

	/**
	 * Find tokens matching a search filter.
	 *
	 * @param principal
	 *        the active user
	 * @param filter
	 *        the filter criteria
	 * @return the matching results
	 * @since 2.2
	 */
	// @formatter:off
	@Operation(operationId = "securityTokenFind",
			summary = "Find security tokens",
			description = """
					Find the security tokens of the account that match search criteria. All the
					matching tokens are returned: the results are not paged.""",
			externalDocs = @ExternalDocumentation(description = "Security token find",
					url = UserApiDocs.USER_API_URL + "#security-token-find"),
			parameters = {
					@Parameter(name = "filter", description = "The search criteria.",
							schema = @Schema(implementation = SecurityTokenFindParameters.class),
							style = ParameterStyle.FORM, explode = Explode.TRUE) })
	@ApiResponse(responseCode = "200", description = "The matching tokens.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "find",
					summary = "Disabled ReadNodeData tokens",
					value = SecurityTokenApiExamples.TOKEN_FIND)))
	// @formatter:on
	@RequestMapping(value = "/find", method = RequestMethod.GET)
	public Result<FilterResults<UserAuthToken, String>> findTokens(Principal principal,
			BasicUserAuthTokenFilter filter) {
		final Long actorUserId = getActorUserId(principal);
		return success(userBiz.listUserAuthTokensForUser(actorUserId, filter));
	}

	/**
	 * Create a new auth token.
	 *
	 * @param principal
	 *        The active user.
	 * @param type
	 *        The type of token to generate.
	 * @param policy
	 *        An optional policy to attach to the token.
	 * @return The generated token, including the token secret.
	 */
	// @formatter:off
	@Operation(operationId = "securityTokenGenerate",
			summary = "Generate a security token",
			description = """
					Generate a new security token, with an optional security policy. The response
					includes the token secret, which no SolarNetwork API returns again, so store it
					somewhere safe.

					A policy that restricts nothing, with no `notAfter` date and with refreshing
					allowed, is not saved.

					""" + UserApiDocs.TOKEN_POLICY_LIMITS_NOTE,
			externalDocs = @ExternalDocumentation(description = "Security token add",
					url = UserApiDocs.USER_API_URL + "#security-token-add"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			description = "An optional security policy for the token.",
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "policy", summary = "Hourly data of one node",
							value = SecurityTokenApiExamples.POLICY)))
	@ApiResponse(responseCode = "200", description = "The new token, with its secret.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "generated",
					summary = "Generated ReadNodeData token",
					value = SecurityTokenApiExamples.TOKEN_GENERATED)))
	// @formatter:on
	@RequestMapping(value = "/generate/{type}", method = RequestMethod.POST)
	public Result<GeneratedUserAuthToken> generateToken(Principal principal,
			@Parameter(
					description = "The type of token to generate.") @PathVariable SecurityTokenType type,
			@RequestBody(required = false) SecurityPolicy policy) {
		final Long actorUserId = getActorUserId(principal);
		UserAuthToken token = userBiz.generateUserAuthToken(actorUserId, type, policy);
		return success(new GeneratedUserAuthToken(token));
	}

	/**
	 * Update token info.
	 *
	 * @param principal
	 *        the actor
	 * @param input
	 *        the token ID, and the name and description to set
	 * @return the result
	 * @since 2.1
	 */
	// @formatter:off
	@Operation(operationId = "securityTokenUpdateInfo",
			summary = "Update a security token's name and description",
			description = """
					Update the name and description of a security token. A token that does not
					exist, or belongs to another account, gets a `403` response.""",
			externalDocs = @ExternalDocumentation(description = "Security token update info",
					url = UserApiDocs.USER_API_URL + "#security-token-update-info"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
			content = @Content(mediaType = MediaType.APPLICATION_FORM_URLENCODED_VALUE,
					schema = @Schema(implementation = SecurityTokenInfoInput.class)))
	@ApiResponse(responseCode = "200", description = "The token was updated.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(value = "/info", method = RequestMethod.POST)
	public Result<Object> update(Principal principal,
			@Parameter(hidden = true) @Valid SecurityTokenInfoInput input) {
		final Long actorUserId = getActorUserId(principal);
		final String tokenId = nonnull(input.getTokenId(), "tokenId");
		final String name = input.getName();
		final String description = input.getDescription();
		UserAuthToken info = new UserAuthToken(tokenId, actorUserId);
		info.setName(name != null && !name.isBlank() ? name : null);
		info.setDescription(description != null && !description.isBlank() ? description : null);
		userBiz.updateUserAuthTokenInfo(actorUserId, tokenId, info);
		return success();
	}

	/**
	 * Delete an existing auth token.
	 *
	 * @param principal
	 *        The active user.
	 * @param tokenId
	 *        The ID of the token to delete.
	 * @param locale
	 *        the locale
	 * @return Success response indicator.
	 */
	// @formatter:off
	@Operation(operationId = "securityTokenDelete",
			summary = "Delete a security token",
			description = """
					Delete a security token. Deleting a token that does not exist also succeeds,
					but a token of another account gets a `403` response.

					A token that a datum input endpoint, instruction input endpoint, datum export, datum
					expire policy, or cloud datum stream was last saved with cannot be deleted, because
					they would stop working without it. It gets a `422` response with the code `DAO.00105`, and the `message` names
					them. Save them in the SolarUser web application or with another token first.""",
			externalDocs = @ExternalDocumentation(description = "Security token delete",
					url = UserApiDocs.USER_API_URL + "#security-token-delete"))
	@ApiResponse(responseCode = "200", description = "The token was deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(value = { "", "/" }, method = RequestMethod.DELETE)
	public ResponseEntity<Result<Object>> deleteToken(Principal principal,
			@Parameter(description = "The ID of the token to delete.",
					example = "5Bt7IkWw42jw_peVVrbR") @RequestParam("tokenId") String tokenId,
			Locale locale) {
		return deleteSupport.deleteToken(getActorUserId(principal), tokenId, locale);
	}

	/**
	 * Merge policy updates into an auth token.
	 *
	 * @param principal
	 *        The active user.
	 * @param tokenId
	 *        The ID of the token to update.
	 * @param policy
	 *        The policy to merge into the token's existing policy.
	 * @return The updated policy.
	 */
	// @formatter:off
	@Operation(operationId = "securityTokenPolicyMerge",
			summary = "Merge into a security token's policy",
			description = """
					Merge a security policy into a token's policy. Each list in the given policy is
					added to the token's list, without duplicates. Each other value given replaces
					the token's value. A token that does not exist, or belongs to another account,
					gets a `403` response.

					""" + UserApiDocs.TOKEN_POLICY_LIMITS_NOTE,
			externalDocs = @ExternalDocumentation(description = "Security token policy add",
					url = UserApiDocs.USER_API_URL + "#security-token-policy-add"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			description = "The policy to merge into the token's policy.",
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "merge", summary = "Add a node and limit sources",
							value = SecurityTokenApiExamples.POLICY_MERGE)))
	@ApiResponse(responseCode = "200", description = "The token, with its merged policy.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "merged",
					summary = "Merged into nodeIds [901]",
					value = SecurityTokenApiExamples.POLICY_MERGE_RESULT)))
	// @formatter:on
	@RequestMapping(value = "/policy", method = RequestMethod.PATCH, consumes = "application/json")
	public Result<UserAuthToken> mergePolicy(Principal principal,
			@Parameter(description = "The ID of the token to update.",
					example = "5Bt7IkWw42jw_peVVrbR") @RequestParam("tokenId") String tokenId,
			@RequestBody SecurityPolicy policy) {
		final Long actorUserId = getActorUserId(principal);
		UserAuthToken token = userBiz.updateUserAuthTokenPolicy(actorUserId, tokenId, policy, false);
		return success(token);
	}

	/**
	 * Replace policy updates in an auth token.
	 *
	 * @param principal
	 *        The active user.
	 * @param tokenId
	 *        The ID of the token to update.
	 * @param policy
	 *        The policy to set in the token.
	 * @return The updated policy.
	 */
	// @formatter:off
	@Operation(operationId = "securityTokenPolicyReplace",
			summary = "Replace a security token's policy",
			description = """
					Replace a token's security policy with the given policy. A token that does not
					exist, or belongs to another account, gets a `403` response.

					""" + UserApiDocs.TOKEN_POLICY_LIMITS_NOTE,
			externalDocs = @ExternalDocumentation(description = "Security token policy store",
					url = UserApiDocs.USER_API_URL + "#security-token-policy-store"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			description = "The policy to set on the token.",
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "replace", summary = "Two nodes, datum paths only",
							value = SecurityTokenApiExamples.POLICY_REPLACE)))
	@ApiResponse(responseCode = "200", description = "The token, with its new policy.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "replaced",
					summary = "Replaced policy",
					value = SecurityTokenApiExamples.POLICY_REPLACE_RESULT)))
	// @formatter:on
	@RequestMapping(value = "/policy", method = RequestMethod.PUT, consumes = "application/json")
	public Result<UserAuthToken> replacePolicy(Principal principal,
			@Parameter(description = "The ID of the token to update.",
					example = "5Bt7IkWw42jw_peVVrbR") @RequestParam("tokenId") String tokenId,
			@RequestBody SecurityPolicy policy) {
		final Long actorUserId = getActorUserId(principal);
		UserAuthToken token = userBiz.updateUserAuthTokenPolicy(actorUserId, tokenId, policy, true);
		return success(token);
	}

	/**
	 * Modify an auth token's status.
	 *
	 * @param principal
	 *        The active user.
	 * @param input
	 *        The ID of the token to update, and the status to set.
	 * @return Success response indicator.
	 */
	// @formatter:off
	@Operation(operationId = "securityTokenUpdateStatus",
			summary = "Update a security token's status",
			description = """
					Update the status of a security token. A `Disabled` token cannot be used until
					it is made `Active` again. A token that does not exist, or belongs to another
					account, gets a `403` response.""",
			externalDocs = @ExternalDocumentation(description = "Security token update status",
					url = UserApiDocs.USER_API_URL + "#security-token-update-status"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
			content = @Content(mediaType = MediaType.APPLICATION_FORM_URLENCODED_VALUE,
					schema = @Schema(implementation = SecurityTokenStatusInput.class)))
	@ApiResponse(responseCode = "200", description = "The token was updated.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(value = "/status", method = RequestMethod.POST)
	public Result<Object> changeStatus(Principal principal,
			@Parameter(hidden = true) @Valid SecurityTokenStatusInput input) {
		final Long actorUserId = getActorUserId(principal);
		userBiz.updateUserAuthTokenStatus(actorUserId, nonnull(input.getTokenId(), "tokenId"),
				nonnull(input.getStatus(), "status"));
		return success();
	}

}
