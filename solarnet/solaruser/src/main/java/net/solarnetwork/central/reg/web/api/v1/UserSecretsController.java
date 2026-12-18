/* ==================================================================
 * UserSecretsController.java - 23/03/2025 11:26:47 am
 *
 * Copyright 2025 SolarNetwork.net Dev Team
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
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import org.springframework.context.annotation.Profile;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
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
import jakarta.validation.Valid;
import net.solarnetwork.central.domain.UserStringCompositePK;
import net.solarnetwork.central.domain.UserStringStringCompositePK;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;
import net.solarnetwork.central.reg.web.domain.secret.SecretApiExamples;
import net.solarnetwork.central.reg.web.domain.secret.UserKeyPairFindParameters;
import net.solarnetwork.central.reg.web.domain.secret.UserSecretFindParameters;
import net.solarnetwork.central.user.biz.UserSecretBiz;
import net.solarnetwork.central.user.config.SolarNetUserConfiguration;
import net.solarnetwork.central.user.dao.BasicUserSecretFilter;
import net.solarnetwork.central.user.domain.UserKeyPair;
import net.solarnetwork.central.user.domain.UserKeyPairInput;
import net.solarnetwork.central.user.domain.UserSecret;
import net.solarnetwork.central.user.domain.UserSecretInput;
import net.solarnetwork.central.web.GlobalExceptionRestController;
import net.solarnetwork.central.web.domain.ApiExamples;
import net.solarnetwork.central.web.domain.ResultResponse;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.domain.Result;

/**
 * Web service API for user secret management.
 *
 * @author matt
 * @version 1.1
 */
@Profile(SolarNetUserConfiguration.USER_SECRETS)
@GlobalExceptionRestController
@RestController("v1UserSecretsController")
@RequestMapping(value = { "/api/v1/sec/user/secrets", "/u/sec/secrets" })
// @formatter:off
@Tag(name = "secret", description = """
		Methods to manage secrets, such as passwords to other systems, for other parts of
		SolarNetwork to use, such as [Cloud Integration
		expressions](https://github.com/SolarNetwork/solarnetwork/wiki/Cloud-Integrations-Expressions#user-secret-functions).

		Save a _key pair_ first, with a password. SolarNetwork stores the key pair encrypted with a
		digest of that password, and stores the digest in a separate secret store. Then save
		_secrets_, each naming the key pair whose public key encrypts it. No method returns a key
		pair's key data or a secret's value.""",
		externalDocs = @ExternalDocumentation(description = "Security details",
				url = UserApiDocs.SECRETS_API_URL + "#security-details"))
// @formatter:on
public class UserSecretsController {

	private final UserSecretBiz biz;

	/**
	 * Constructor.
	 *
	 * @param userSecretBiz
	 *        the user secret service
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public UserSecretsController(UserSecretBiz userSecretBiz) {
		super();
		this.biz = requireNonNullArgument(userSecretBiz, "userSecretBiz");
	}

	/**
	 * List the available key pairs.
	 *
	 * @param filter
	 *        the search criteria
	 * @return the matching key pairs
	 */
	// @formatter:off
	@Operation(operationId = "secretKeyPairList",
			summary = "List key pairs",
			description = """
					List the key pairs of the account that match optional search criteria, sorted by
					name.""",
			externalDocs = @ExternalDocumentation(description = "Key pair list",
					url = UserApiDocs.SECRETS_API_URL + "#key-pair-list"),
			parameters = {
					@Parameter(name = "filter", description = "The search criteria.",
							schema = @Schema(implementation = UserKeyPairFindParameters.class),
							style = ParameterStyle.FORM, explode = Explode.TRUE) })
	@ApiResponse(responseCode = "200", description = "The matching key pairs.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "list", summary = "Key pairs",
					value = SecretApiExamples.KEY_PAIR_LIST)))
	// @formatter:on
	@RequestMapping(value = "/key-pair", method = RequestMethod.GET)
	public Result<FilterResults<? extends UserKeyPair, UserStringCompositePK>> listUserKeyPairs(
			BasicUserSecretFilter filter) {
		var result = biz.listKeyPairsForUser(getCurrentActorUserId(), filter);
		return success(result);
	}

	/**
	 * Save a key pair.
	 *
	 * @param input
	 *        the input information
	 * @return the matching key pairs
	 */
	// @formatter:off
	@Operation(operationId = "secretKeyPairSave",
			summary = "Save a key pair",
			description = """
					Save a key pair, replacing any with the same name. Secrets saved with the key pair
					it replaces can no longer be decrypted, unless the key is the same.""",
			externalDocs = @ExternalDocumentation(description = "Key pair save",
					url = UserApiDocs.SECRETS_API_URL + "#key-pair-save"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "keyPair", summary = "Key pair",
							value = SecretApiExamples.KEY_PAIR_INPUT)))
	@ApiResponse(responseCode = "200", description = "The saved key pair.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "keyPair", summary = "Key pair",
					value = SecretApiExamples.KEY_PAIR)))
	// @formatter:on
	@RequestMapping(value = "/key-pair", method = RequestMethod.POST)
	public Result<UserKeyPair> saveUserKeyPair(@Valid @RequestBody UserKeyPairInput input) {
		var result = biz.saveUserKeyPair(getCurrentActorUserId(), input);
		return success(result);
	}

	/**
	 * Delete a key pair.
	 *
	 * @param key
	 *        the key of the key pair to delete
	 * @return success result
	 */
	// @formatter:off
	@Operation(operationId = "secretKeyPairDelete",
			summary = "Delete a key pair",
			description = """
					Delete a key pair. Its secrets are not deleted, but can no longer be decrypted:
					delete them too. A key pair that does not exist is ignored.""",
			externalDocs = @ExternalDocumentation(description = "Key pair delete",
					url = UserApiDocs.SECRETS_API_URL + "#key-pair-delete"))
	@ApiResponse(responseCode = "200", description = "The key pair was deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(value = "/key-pair", method = RequestMethod.DELETE)
	public Result<Void> deleteUserKeyPair(@Parameter(description = "The name of the key pair to delete.",
			example = "c2c/i9n") @RequestParam("key") String key) {
		biz.deleteUserKeyPair(getCurrentActorUserId(), key);
		return success();
	}

	/**
	 * List the available secrets.
	 *
	 * @param filter
	 *        the search criteria
	 * @return the matching key pairs
	 */
	// @formatter:off
	@Operation(operationId = "secretList",
			summary = "List secrets",
			description = """
					List the secrets of the account that match optional search criteria, sorted by
					topic and then name.""",
			externalDocs = @ExternalDocumentation(description = "Secret list",
					url = UserApiDocs.SECRETS_API_URL + "#secret-list"),
			parameters = {
					@Parameter(name = "filter", description = "The search criteria.",
							schema = @Schema(implementation = UserSecretFindParameters.class),
							style = ParameterStyle.FORM, explode = Explode.TRUE) })
	@ApiResponse(responseCode = "200", description = "The matching secrets.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "list",
					summary = "The first page of secrets", value = SecretApiExamples.SECRET_LIST)))
	// @formatter:on
	@RequestMapping(value = "/secret", method = RequestMethod.GET)
	public Result<FilterResults<? extends UserSecret, UserStringStringCompositePK>> listUserSecrets(
			BasicUserSecretFilter filter) {
		var result = biz.listSecretsForUser(getCurrentActorUserId(), filter);
		return success(result);
	}

	/**
	 * Save a secret.
	 *
	 * @param input
	 *        the input information
	 * @return the matching key pairs
	 */
	// @formatter:off
	@Operation(operationId = "secretSave",
			summary = "Save a secret",
			description = """
					Save a secret, replacing any with the same topic and name. The secret is encrypted
					with the public key of the key pair its `topic` names. A `topic` that names no key
					pair gets a `403` response.""",
			externalDocs = @ExternalDocumentation(description = "Secret save",
					url = UserApiDocs.SECRETS_API_URL + "#secret-save"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "secret", summary = "Secret as text",
							value = SecretApiExamples.SECRET_INPUT)))
	@ApiResponse(responseCode = "200", description = "The saved secret.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "secret", summary = "Secret",
					value = SecretApiExamples.SECRET)))
	// @formatter:on
	@RequestMapping(value = "/secret", method = RequestMethod.POST)
	public Result<UserSecret> saveUserSecret(@Valid @RequestBody UserSecretInput input) {
		var result = biz.saveUserSecret(getCurrentActorUserId(), input);
		return success(result);
	}

	/**
	 * Delete a key pair.
	 *
	 * @param topic
	 *        the topic of the key pair to delete
	 * @param key
	 *        the key of the key pair to delete
	 * @return success result
	 */
	// @formatter:off
	@Operation(operationId = "secretDelete",
			summary = "Delete a secret",
			description = "Delete a secret. A secret that does not exist is ignored.",
			externalDocs = @ExternalDocumentation(description = "Secret delete",
					url = UserApiDocs.SECRETS_API_URL + "#secret-delete"))
	@ApiResponse(responseCode = "200", description = "The secret was deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(value = "/secret", method = RequestMethod.DELETE)
	public Result<Void> deleteUserSecret(
			@Parameter(description = "The topic of the secret to delete.",
					example = "c2c/i9n") @RequestParam("topic") String topic,
			@Parameter(description = "The name of the secret to delete.",
					example = "my-service-password") @RequestParam("key") String key) {
		biz.deleteUserSecret(getCurrentActorUserId(), topic, key);
		return success();
	}

}
