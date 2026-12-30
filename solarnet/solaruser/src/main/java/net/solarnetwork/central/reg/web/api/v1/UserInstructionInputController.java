/* ==================================================================
 * UserInstructionInputController.java - 30/03/2024 7:38:00 am
 *
 * Copyright 2024 SolarNetwork.net Dev Team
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
import static net.solarnetwork.central.web.WebUtils.maxUploadSizeExceededInputStream;
import static net.solarnetwork.central.web.WebUtils.uriWithoutHost;
import static net.solarnetwork.domain.Result.success;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.fromMethodCall;
import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URLDecoder;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.FileCopyUtils;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.ExternalDocumentation;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.Explode;
import io.swagger.v3.oas.annotations.enums.ParameterStyle;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.domain.UserUuidLongCompositePK;
import net.solarnetwork.central.domain.UserUuidPK;
import net.solarnetwork.central.inin.config.SolarNetInstructionInputConfiguration;
import net.solarnetwork.central.inin.dao.BasicFilter;
import net.solarnetwork.central.inin.domain.CredentialConfiguration;
import net.solarnetwork.central.inin.domain.EndpointAuthConfiguration;
import net.solarnetwork.central.inin.domain.EndpointConfiguration;
import net.solarnetwork.central.inin.domain.TransformConfiguration.RequestTransformConfiguration;
import net.solarnetwork.central.inin.domain.TransformConfiguration.ResponseTransformConfiguration;
import net.solarnetwork.central.reg.web.domain.ConfigurableServiceInfoListResultResponse;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;
import net.solarnetwork.central.reg.web.domain.inin.InstructionInputApiDocs;
import net.solarnetwork.central.reg.web.domain.inin.InstructionInputApiExamples;
import net.solarnetwork.central.reg.web.domain.inin.InstructionInputCredentialFindParameters;
import net.solarnetwork.central.reg.web.domain.inin.InstructionInputEndpointAuthorizationFindParameters;
import net.solarnetwork.central.reg.web.domain.inin.InstructionInputEndpointFindParameters;
import net.solarnetwork.central.reg.web.domain.inin.InstructionInputTransformFindParameters;
import net.solarnetwork.central.user.inin.biz.UserInstructionInputBiz;
import net.solarnetwork.central.user.inin.domain.CredentialConfigurationInput;
import net.solarnetwork.central.user.inin.domain.EndpointAuthConfigurationInput;
import net.solarnetwork.central.user.inin.domain.EndpointConfigurationInput;
import net.solarnetwork.central.user.inin.domain.TransformConfigurationInput.RequestTransformConfigurationInput;
import net.solarnetwork.central.user.inin.domain.TransformConfigurationInput.ResponseTransformConfigurationInput;
import net.solarnetwork.central.user.inin.domain.TransformInstructionResults;
import net.solarnetwork.central.user.inin.domain.TransformOutput;
import net.solarnetwork.central.web.GlobalExceptionRestController;
import net.solarnetwork.central.web.domain.ApiExamples;
import net.solarnetwork.central.web.domain.ResultResponse;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.domain.LocalizedServiceInfo;
import net.solarnetwork.domain.Result;

/**
 * Web service API for Instruction Input (ININ) management.
 *
 * @author matt
 * @version 1.2
 */
@Profile(SolarNetInstructionInputConfiguration.INSTRUCTION_INPUT)
@GlobalExceptionRestController
@RestController("v1InstructionInputController")
@RequestMapping(value = { "/api/v1/sec/user/inin", "/u/sec/inin" })
// @formatter:off
@Tag(name = "instruction-input", description = """
		Methods to manage Instruction Input Endpoints (ININ): URLs that other systems can post their own
		messages to, for SolarNetwork to convert to instructions for nodes. The response has the results
		of the instructions, in the form that the other system needs.

		- An **endpoint** has the ID to use in the URL, and the nodes to give the instructions to.
		- A **request transform** converts the posted message to instructions.
		- A **response transform** converts the results of the instructions to the response. Endpoints
		  can share transforms.
		- A **credential** is a username and password, or an OAuth client, to post messages with.
		- An **authorization** allows a credential to post to an endpoint.

		It can take up to 10 minutes before a change is used for posted messages.

		The account needs the `ROLE_INSTRUCTION_INPUT` authority for these methods, which SolarNetwork
		grants on request. Without it, they get a `403` response.""",
		externalDocs = @ExternalDocumentation(description = "Instruction input guide",
				url = UserApiDocs.INSTRUCTION_INPUT_GUIDE_URL))
// @formatter:on
public class UserInstructionInputController {

	private final UserInstructionInputBiz userInstructionInputBiz;
	private final long maxInstructionInputLength;

	/**
	 * Constructor.
	 *
	 * @param userInstructionInputBiz
	 *        the service
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public UserInstructionInputController(UserInstructionInputBiz userInstructionInputBiz,
			@Value("${app.inin.max-input-length}") long maxInstructionInputLength) {
		super();
		this.userInstructionInputBiz = requireNonNullArgument(userInstructionInputBiz,
				"userInstructionInputBiz");
		this.maxInstructionInputLength = maxInstructionInputLength;
	}

	/**
	 * List the available request transform services.
	 *
	 * @param locale
	 *        the desired locale
	 * @return the services
	 */
	// @formatter:off
	@Operation(operationId = "instructionInputRequestTransformServiceList",
			summary = "List request transform services",
			description = """
					List the services that can convert posted messages to instructions, with the
					settings of each. At the moment there is one, that uses an XSLT stylesheet. The names and
					descriptions are in the language of the `Accept-Language` header, if a translation is
					available.""",
			externalDocs = @ExternalDocumentation(description = "Request Transform Service list",
					url = UserApiDocs.INSTRUCTION_INPUT_API_URL + "#request-transform-service-list"))
	@ApiResponse(responseCode = "200", description = "The request transform services.", content = {
			@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					schema = @Schema(implementation = ConfigurableServiceInfoListResultResponse.class),
					examples = @ExampleObject(name = "list", summary = "The transform services",
							value = InstructionInputApiExamples.REQUEST_TRANSFORM_SERVICES)),
			@Content(mediaType = MediaType.APPLICATION_CBOR_VALUE,
					schema = @Schema(implementation = ConfigurableServiceInfoListResultResponse.class)) })
	// @formatter:on
	@RequestMapping(value = "/services/request-transform", method = RequestMethod.GET)
	public Result<Iterable<LocalizedServiceInfo>> availableRequestTransformServices(Locale locale) {
		Iterable<LocalizedServiceInfo> result = userInstructionInputBiz
				.availableRequestTransformServices(locale);
		return success(result);
	}

	/**
	 * List the available response transform services.
	 *
	 * @param locale
	 *        the desired locale
	 * @return the services
	 */
	// @formatter:off
	@Operation(operationId = "instructionInputResponseTransformServiceList",
			summary = "List response transform services",
			description = """
					List the services that can convert the results of instructions to a response, with the
					settings of each. At the moment there is one, that uses an XSLT stylesheet. The names and
					descriptions are in the language of the `Accept-Language` header, if a translation is
					available.""",
			externalDocs = @ExternalDocumentation(description = "Response Transform Service list",
					url = UserApiDocs.INSTRUCTION_INPUT_API_URL + "#response-transform-service-list"))
	@ApiResponse(responseCode = "200", description = "The response transform services.", content = {
			@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					schema = @Schema(implementation = ConfigurableServiceInfoListResultResponse.class),
					examples = @ExampleObject(name = "list", summary = "The transform services",
							value = InstructionInputApiExamples.RESPONSE_TRANSFORM_SERVICES)),
			@Content(mediaType = MediaType.APPLICATION_CBOR_VALUE,
					schema = @Schema(implementation = ConfigurableServiceInfoListResultResponse.class)) })
	// @formatter:on
	@RequestMapping(value = "/services/response-transform", method = RequestMethod.GET)
	public Result<Iterable<LocalizedServiceInfo>> availableResponseTransformServices(Locale locale) {
		Iterable<LocalizedServiceInfo> result = userInstructionInputBiz
				.availableResponseTransformServices(locale);
		return success(result);
	}

	/**
	 * List credentials.
	 *
	 * @param filter
	 *        the search criteria
	 * @return the matching credentials
	 */
	// @formatter:off
	@Operation(operationId = "instructionInputCredentialList",
			summary = "List credentials",
			description = """
					List the credentials of the account that match optional search criteria, sorted by ID.""",
			externalDocs = @ExternalDocumentation(description = "Credential list",
					url = UserApiDocs.INSTRUCTION_INPUT_API_URL + "#credential-list"),
			parameters = {
					@Parameter(name = "filter", description = "The search criteria.",
							schema = @Schema(implementation = InstructionInputCredentialFindParameters.class),
							style = ParameterStyle.FORM, explode = Explode.TRUE) })
	@ApiResponse(responseCode = "200", description = "The matching credentials.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "list", summary = "One credential",
					value = InstructionInputApiExamples.CREDENTIAL_LIST)))
	// @formatter:on
	@RequestMapping(value = "/credentials", method = RequestMethod.GET)
	public Result<FilterResults<CredentialConfiguration, UserLongCompositePK>> listCredentialConfigurations(
			BasicFilter filter) {
		FilterResults<CredentialConfiguration, UserLongCompositePK> result = userInstructionInputBiz
				.configurationsForUser(getCurrentActorUserId(), filter, CredentialConfiguration.class);
		return success(result);
	}

	/**
	 * Create a credential.
	 *
	 * @param input
	 *        the credential to create
	 * @return the created credential
	 */
	// @formatter:off
	@Operation(operationId = "instructionInputCredentialCreate",
			summary = "Create a credential",
			description = """
					Create a credential: a username and password, or an OAuth client. To post messages with it,
					authorize it for one or more endpoints. The [instruction input
					guide](""" + UserApiDocs.INSTRUCTION_INPUT_GUIDE_URL + """
					#oauth) describes how to use OAuth.

					""" + InstructionInputApiDocs.CREDENTIAL_SAVE_NOTE,
			externalDocs = @ExternalDocumentation(description = "Credential create",
					url = UserApiDocs.INSTRUCTION_INPUT_API_URL + "#credential-create"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = {
							@ExampleObject(name = "credential", summary = "A credential that expires",
									value = InstructionInputApiExamples.CREDENTIAL_INPUT),
							@ExampleObject(name = "oauth", summary = "An OAuth credential",
									value = InstructionInputApiExamples.OAUTH_CREDENTIAL_INPUT) }))
	@ApiResponse(responseCode = "201", description = "The created credential, with its ID.",
			useReturnTypeSchema = true,
			headers = @Header(name = "Location", description = "The path of the created credential.",
					schema = @Schema(type = "string",
							example = "/solaruser/api/v1/sec/user/inin/credentials/1")),
			content = @Content(examples = {
					@ExampleObject(name = "credential", summary = "A credential",
							value = InstructionInputApiExamples.CREDENTIAL),
					@ExampleObject(name = "oauth", summary = "An OAuth credential",
							value = InstructionInputApiExamples.OAUTH_CREDENTIAL) }))
	// @formatter:on
	@RequestMapping(value = "/credentials", method = RequestMethod.POST)
	public ResponseEntity<Result<CredentialConfiguration>> createCredentialConfiguration(
			@Valid @RequestBody CredentialConfigurationInput input) {
		UserLongCompositePK id = UserLongCompositePK.unassignedEntityIdKey(getCurrentActorUserId());
		CredentialConfiguration result = userInstructionInputBiz.saveConfiguration(id, input);
		URI loc = uriWithoutHost(fromMethodCall(on(UserInstructionInputController.class)
				.getCredentialConfiguration(result.getCredentialId())));
		return ResponseEntity.created(loc).body(success(result));
	}

	/**
	 * Get a credential.
	 *
	 * @param credentialId
	 *        the ID of the credential to get
	 * @return the credential
	 */
	// @formatter:off
	@Operation(operationId = "instructionInputCredentialView",
			summary = "View a credential",
			description = """
					View a credential. The password is never given.
					""" + InstructionInputApiDocs.UNKNOWN_CREDENTIAL_NOTE,
			externalDocs = @ExternalDocumentation(description = "Credential view",
					url = UserApiDocs.INSTRUCTION_INPUT_API_URL + "#credential-view"))
	@ApiResponse(responseCode = "200", description = "The credential.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "credential", summary = "A credential",
					value = InstructionInputApiExamples.CREDENTIAL)))
	// @formatter:on
	@RequestMapping(value = "/credentials/{credentialId}", method = RequestMethod.GET)
	public Result<CredentialConfiguration> getCredentialConfiguration(
			@Parameter(description = "The ID of the credential to view.",
					example = "1") @PathVariable Long credentialId) {
		UserLongCompositePK id = new UserLongCompositePK(getCurrentActorUserId(), credentialId);
		return success(userInstructionInputBiz.configurationForId(id, CredentialConfiguration.class));
	}

	/**
	 * Update a credential.
	 *
	 * @param credentialId
	 *        the ID of the credential to update
	 * @param input
	 *        the credential to save
	 * @return the saved credential
	 */
	// @formatter:off
	@Operation(operationId = "instructionInputCredentialUpdate",
			summary = "Update a credential",
			description = """
					Replace a credential with the complete one given. Without a `password` the saved one is
					kept, or removed with `oauth`.
					""" + InstructionInputApiDocs.UNKNOWN_CREDENTIAL_NOTE + "\n"
					+ InstructionInputApiDocs.CREDENTIAL_SAVE_NOTE + "\n\n" + InstructionInputApiDocs.SAVED_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "Credential update",
					url = UserApiDocs.INSTRUCTION_INPUT_API_URL + "#credential-update"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = {
							@ExampleObject(name = "credential", summary = "A credential that expires",
									value = InstructionInputApiExamples.CREDENTIAL_INPUT),
							@ExampleObject(name = "oauth", summary = "An OAuth credential",
									value = InstructionInputApiExamples.OAUTH_CREDENTIAL_INPUT) }))
	@ApiResponse(responseCode = "200", description = "The saved credential.",
			useReturnTypeSchema = true,
			content = @Content(examples = {
					@ExampleObject(name = "credential", summary = "A credential",
							value = InstructionInputApiExamples.CREDENTIAL),
					@ExampleObject(name = "oauth", summary = "An OAuth credential",
							value = InstructionInputApiExamples.OAUTH_CREDENTIAL) }))
	// @formatter:on
	@RequestMapping(value = "/credentials/{credentialId}", method = RequestMethod.PUT)
	public Result<CredentialConfiguration> updateCredentialConfiguration(
			@Parameter(description = "The ID of the credential to update.",
					example = "1") @PathVariable Long credentialId,
			@Valid @RequestBody CredentialConfigurationInput input) {
		UserLongCompositePK id = new UserLongCompositePK(getCurrentActorUserId(), credentialId);
		CredentialConfiguration result = userInstructionInputBiz.saveConfiguration(id, input);
		return success(result);
	}

	/**
	 * Update the enabled status of a credential.
	 *
	 * @param credentialId
	 *        the ID of the credential to update
	 * @param enabled
	 *        the enabled status to set
	 * @return an empty result
	 */
	// @formatter:off
	@Operation(operationId = "instructionInputCredentialEnable",
			summary = "Enable or disable a credential",
			description = """
					Enable or disable a credential, for all endpoints that it is authorized for.
					""" + InstructionInputApiDocs.UNKNOWN_CREDENTIAL_NOTE + "\n\n"
					+ InstructionInputApiDocs.SAVED_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "Credential update enabled",
					url = UserApiDocs.INSTRUCTION_INPUT_API_URL + "#credential-update-enabled"))
	@ApiResponse(responseCode = "200", description = "The credential was updated.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(value = "/credentials/{credentialId}/enabled/{enabled}", method = RequestMethod.POST)
	public Result<Void> enableCredentialConfiguration(
			@Parameter(description = "The ID of the credential to update.",
					example = "1") @PathVariable Long credentialId,
			@Parameter(description = "`true` to enable, or `false` to disable.",
					example = "true") @PathVariable boolean enabled) {
		UserLongCompositePK id = new UserLongCompositePK(getCurrentActorUserId(), credentialId);
		userInstructionInputBiz.enableConfiguration(id, enabled, CredentialConfiguration.class);
		return success();
	}

	/**
	 * Delete a credential.
	 *
	 * @param credentialId
	 *        the ID of the credential to delete
	 * @return an empty result
	 */
	// @formatter:off
	@Operation(operationId = "instructionInputCredentialDelete",
			summary = "Delete a credential",
			description = """
					Delete a credential, with its authorizations for endpoints. A credential that does not exist
					is ignored.

					""" + InstructionInputApiDocs.SAVED_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "Credential delete",
					url = UserApiDocs.INSTRUCTION_INPUT_API_URL + "#credential-delete"))
	@ApiResponse(responseCode = "200", description = "The credential was deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(value = "/credentials/{credentialId}", method = RequestMethod.DELETE)
	public Result<Void> deleteCredentialConfiguration(
			@Parameter(description = "The ID of the credential to delete.",
					example = "1") @PathVariable Long credentialId) {
		UserLongCompositePK id = new UserLongCompositePK(getCurrentActorUserId(), credentialId);
		userInstructionInputBiz.deleteConfiguration(id, CredentialConfiguration.class);
		return success();
	}

	/**
	 * List request transforms.
	 *
	 * @param filter
	 *        the search criteria
	 * @return the matching request transforms
	 */
	// @formatter:off
	@Operation(operationId = "instructionInputRequestTransformList",
			summary = "List request transforms",
			description = """
					List the request transforms of the account that match optional search criteria, sorted by ID.""",
			externalDocs = @ExternalDocumentation(description = "Request Transform list",
					url = UserApiDocs.INSTRUCTION_INPUT_API_URL + "#request-transform-list"),
			parameters = {
					@Parameter(name = "filter", description = "The search criteria.",
							schema = @Schema(implementation = InstructionInputTransformFindParameters.class),
							style = ParameterStyle.FORM, explode = Explode.TRUE) })
	@ApiResponse(responseCode = "200", description = "The matching request transforms.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "list", summary = "One request transform",
					value = InstructionInputApiExamples.REQUEST_TRANSFORM_LIST)))
	// @formatter:on
	@RequestMapping(value = "/request-transforms", method = RequestMethod.GET)
	public Result<FilterResults<RequestTransformConfiguration, UserLongCompositePK>> listRequestTransformConfigurations(
			BasicFilter filter) {
		FilterResults<RequestTransformConfiguration, UserLongCompositePK> result = userInstructionInputBiz
				.configurationsForUser(getCurrentActorUserId(), filter,
						RequestTransformConfiguration.class);
		return success(result);
	}

	/**
	 * Create a request transform.
	 *
	 * @param input
	 *        the transform to create
	 * @return the created request transform
	 */
	// @formatter:off
	@Operation(operationId = "instructionInputRequestTransformCreate",
			summary = "Create a request transform",
			description = """
					Create a request transform, that converts posted messages to instructions. The
					[instruction input guide](""" + UserApiDocs.INSTRUCTION_INPUT_GUIDE_URL + """
					#xslt-request-transform-service) describes the JSON that an XSLT stylesheet must make, and
					the parameters it is given.

					""" + InstructionInputApiDocs.TRANSFORM_SAVE_NOTE,
			externalDocs = @ExternalDocumentation(description = "Request Transform create",
					url = UserApiDocs.INSTRUCTION_INPUT_API_URL + "#request-transform-create"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "transform", summary = "Convert JSON like {\"watts\":1500}",
							value = InstructionInputApiExamples.REQUEST_TRANSFORM_INPUT)))
	@ApiResponse(responseCode = "201", description = "The created request transform, with its ID.",
			useReturnTypeSchema = true,
			headers = @Header(name = "Location", description = "The path of the created request transform.",
					schema = @Schema(type = "string",
							example = "/solaruser/api/v1/sec/user/inin/request-transforms/1")),
			content = @Content(examples = @ExampleObject(name = "transform", summary = "A request transform",
					value = InstructionInputApiExamples.REQUEST_TRANSFORM)))
	// @formatter:on
	@RequestMapping(value = "/request-transforms", method = RequestMethod.POST)
	public ResponseEntity<Result<RequestTransformConfiguration>> createRequestTransformConfiguration(
			@Valid @RequestBody RequestTransformConfigurationInput input) {
		UserLongCompositePK id = UserLongCompositePK.unassignedEntityIdKey(getCurrentActorUserId());
		RequestTransformConfiguration result = userInstructionInputBiz.saveConfiguration(id, input);
		URI loc = uriWithoutHost(fromMethodCall(on(UserInstructionInputController.class)
				.getRequestTransformConfiguration(result.getTransformId())));
		return ResponseEntity.created(loc).body(success(result));
	}

	/**
	 * Get a request transform.
	 *
	 * @param transformId
	 *        the ID of the transform to get
	 * @return the transform
	 */
	// @formatter:off
	@Operation(operationId = "instructionInputRequestTransformView",
			summary = "View a request transform",
			description = """
					View a request transform.
					""" + InstructionInputApiDocs.UNKNOWN_TRANSFORM_NOTE,
			externalDocs = @ExternalDocumentation(description = "Request Transform view",
					url = UserApiDocs.INSTRUCTION_INPUT_API_URL + "#request-transform-view"))
	@ApiResponse(responseCode = "200", description = "The transform.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "transform", summary = "A request transform",
					value = InstructionInputApiExamples.REQUEST_TRANSFORM)))
	// @formatter:on
	@RequestMapping(value = "/request-transforms/{transformId}", method = RequestMethod.GET)
	public Result<RequestTransformConfiguration> getRequestTransformConfiguration(
			@Parameter(description = "The ID of the transform to view.",
					example = "1") @PathVariable Long transformId) {
		UserLongCompositePK id = new UserLongCompositePK(getCurrentActorUserId(), transformId);
		return success(
				userInstructionInputBiz.configurationForId(id, RequestTransformConfiguration.class));
	}

	/**
	 * Update a request transform.
	 *
	 * @param transformId
	 *        the ID of the transform to update
	 * @param input
	 *        the transform to save
	 * @return the saved request transform
	 */
	// @formatter:off
	@Operation(operationId = "instructionInputRequestTransformUpdate",
			summary = "Update a request transform",
			description = """
					Replace a request transform with the complete one given.
					""" + InstructionInputApiDocs.UNKNOWN_TRANSFORM_NOTE + "\n" + InstructionInputApiDocs.TRANSFORM_SAVE_NOTE + "\n\n"
					+ InstructionInputApiDocs.SAVED_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "Request Transform update",
					url = UserApiDocs.INSTRUCTION_INPUT_API_URL + "#request-transform-update"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "transform", summary = "Convert JSON like {\"watts\":1500}",
							value = InstructionInputApiExamples.REQUEST_TRANSFORM_INPUT)))
	@ApiResponse(responseCode = "200", description = "The saved request transform.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "transform", summary = "A request transform",
					value = InstructionInputApiExamples.REQUEST_TRANSFORM)))
	// @formatter:on
	@RequestMapping(value = "/request-transforms/{transformId}", method = RequestMethod.PUT)
	public Result<RequestTransformConfiguration> updateRequestTransformConfiguration(
			@Parameter(description = "The ID of the transform to update.",
					example = "1") @PathVariable Long transformId,
			@Valid @RequestBody RequestTransformConfigurationInput input) {
		UserLongCompositePK id = new UserLongCompositePK(getCurrentActorUserId(), transformId);
		RequestTransformConfiguration result = userInstructionInputBiz.saveConfiguration(id, input);
		return success(result);
	}

	/**
	 * Delete a request transform.
	 *
	 * @param transformId
	 *        the ID of the transform to delete
	 * @return an empty result
	 */
	// @formatter:off
	@Operation(operationId = "instructionInputRequestTransformDelete",
			summary = "Delete a request transform",
			description = """
					Delete a request transform.
					""" + InstructionInputApiDocs.TRANSFORM_DELETE_NOTE + "\n\n"
					+ InstructionInputApiDocs.SAVED_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "Request Transform delete",
					url = UserApiDocs.INSTRUCTION_INPUT_API_URL + "#request-transform-delete"))
	@ApiResponse(responseCode = "200", description = "The transform was deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(value = "/request-transforms/{transformId}", method = RequestMethod.DELETE)
	public Result<Void> deleteRequestTransformConfiguration(
			@Parameter(description = "The ID of the transform to delete.",
					example = "1") @PathVariable Long transformId) {
		UserLongCompositePK id = new UserLongCompositePK(getCurrentActorUserId(), transformId);
		userInstructionInputBiz.deleteConfiguration(id, RequestTransformConfiguration.class);
		return success();
	}

	/**
	 * List response transforms.
	 *
	 * @param filter
	 *        the search criteria
	 * @return the matching response transforms
	 */
	// @formatter:off
	@Operation(operationId = "instructionInputResponseTransformList",
			summary = "List response transforms",
			description = """
					List the response transforms of the account that match optional search criteria, sorted by ID.""",
			externalDocs = @ExternalDocumentation(description = "Response Transform list",
					url = UserApiDocs.INSTRUCTION_INPUT_API_URL + "#response-transform-list"),
			parameters = {
					@Parameter(name = "filter", description = "The search criteria.",
							schema = @Schema(implementation = InstructionInputTransformFindParameters.class),
							style = ParameterStyle.FORM, explode = Explode.TRUE) })
	@ApiResponse(responseCode = "200", description = "The matching response transforms.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "list", summary = "One response transform",
					value = InstructionInputApiExamples.RESPONSE_TRANSFORM_LIST)))
	// @formatter:on
	@RequestMapping(value = "/response-transforms", method = RequestMethod.GET)
	public Result<FilterResults<ResponseTransformConfiguration, UserLongCompositePK>> listResponseTransformConfigurations(
			BasicFilter filter) {
		FilterResults<ResponseTransformConfiguration, UserLongCompositePK> result = userInstructionInputBiz
				.configurationsForUser(getCurrentActorUserId(), filter,
						ResponseTransformConfiguration.class);
		return success(result);
	}

	/**
	 * Create a response transform.
	 *
	 * @param input
	 *        the transform to create
	 * @return the created response transform
	 */
	// @formatter:off
	@Operation(operationId = "instructionInputResponseTransformCreate",
			summary = "Create a response transform",
			description = """
					Create a response transform, that converts the results of instructions to the response of
					a post. The [instruction input guide](""" + UserApiDocs.INSTRUCTION_INPUT_GUIDE_URL + """
					#xslt-response-transform-service) describes the parameters that an XSLT stylesheet is
					given.

					""" + InstructionInputApiDocs.TRANSFORM_SAVE_NOTE,
			externalDocs = @ExternalDocumentation(description = "Response Transform create",
					url = UserApiDocs.INSTRUCTION_INPUT_API_URL + "#response-transform-create"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "transform", summary = "Give {\"done\":true} if all is completed",
							value = InstructionInputApiExamples.RESPONSE_TRANSFORM_INPUT)))
	@ApiResponse(responseCode = "201", description = "The created response transform, with its ID.",
			useReturnTypeSchema = true,
			headers = @Header(name = "Location", description = "The path of the created response transform.",
					schema = @Schema(type = "string",
							example = "/solaruser/api/v1/sec/user/inin/response-transforms/1")),
			content = @Content(examples = @ExampleObject(name = "transform", summary = "A response transform",
					value = InstructionInputApiExamples.RESPONSE_TRANSFORM)))
	// @formatter:on
	@RequestMapping(value = "/response-transforms", method = RequestMethod.POST)
	public ResponseEntity<Result<ResponseTransformConfiguration>> createResponseTransformConfiguration(
			@Valid @RequestBody ResponseTransformConfigurationInput input) {
		UserLongCompositePK id = UserLongCompositePK.unassignedEntityIdKey(getCurrentActorUserId());
		ResponseTransformConfiguration result = userInstructionInputBiz.saveConfiguration(id, input);
		URI loc = uriWithoutHost(fromMethodCall(on(UserInstructionInputController.class)
				.getResponseTransformConfiguration(result.getTransformId())));
		return ResponseEntity.created(loc).body(success(result));
	}

	/**
	 * Get a response transform.
	 *
	 * @param transformId
	 *        the ID of the transform to get
	 * @return the transform
	 */
	// @formatter:off
	@Operation(operationId = "instructionInputResponseTransformView",
			summary = "View a response transform",
			description = """
					View a response transform.
					""" + InstructionInputApiDocs.UNKNOWN_TRANSFORM_NOTE,
			externalDocs = @ExternalDocumentation(description = "Response Transform view",
					url = UserApiDocs.INSTRUCTION_INPUT_API_URL + "#response-transform-view"))
	@ApiResponse(responseCode = "200", description = "The transform.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "transform", summary = "A response transform",
					value = InstructionInputApiExamples.RESPONSE_TRANSFORM)))
	// @formatter:on
	@RequestMapping(value = "/response-transforms/{transformId}", method = RequestMethod.GET)
	public Result<ResponseTransformConfiguration> getResponseTransformConfiguration(
			@Parameter(description = "The ID of the transform to view.",
					example = "1") @PathVariable Long transformId) {
		UserLongCompositePK id = new UserLongCompositePK(getCurrentActorUserId(), transformId);
		return success(
				userInstructionInputBiz.configurationForId(id, ResponseTransformConfiguration.class));
	}

	/**
	 * Update a response transform.
	 *
	 * @param transformId
	 *        the ID of the transform to update
	 * @param input
	 *        the transform to save
	 * @return the saved response transform
	 */
	// @formatter:off
	@Operation(operationId = "instructionInputResponseTransformUpdate",
			summary = "Update a response transform",
			description = """
					Replace a response transform with the complete one given.
					""" + InstructionInputApiDocs.UNKNOWN_TRANSFORM_NOTE + "\n" + InstructionInputApiDocs.TRANSFORM_SAVE_NOTE + "\n\n"
					+ InstructionInputApiDocs.SAVED_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "Response Transform update",
					url = UserApiDocs.INSTRUCTION_INPUT_API_URL + "#response-transform-update"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "transform", summary = "Give {\"done\":true} if all is completed",
							value = InstructionInputApiExamples.RESPONSE_TRANSFORM_INPUT)))
	@ApiResponse(responseCode = "200", description = "The saved response transform.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "transform", summary = "A response transform",
					value = InstructionInputApiExamples.RESPONSE_TRANSFORM)))
	// @formatter:on
	@RequestMapping(value = "/response-transforms/{transformId}", method = RequestMethod.PUT)
	public Result<ResponseTransformConfiguration> updateResponseTransformConfiguration(
			@Parameter(description = "The ID of the transform to update.",
					example = "1") @PathVariable Long transformId,
			@Valid @RequestBody ResponseTransformConfigurationInput input) {
		UserLongCompositePK id = new UserLongCompositePK(getCurrentActorUserId(), transformId);
		ResponseTransformConfiguration result = userInstructionInputBiz.saveConfiguration(id, input);
		return success(result);
	}

	/**
	 * Delete a response transform.
	 *
	 * @param transformId
	 *        the ID of the transform to delete
	 * @return an empty result
	 */
	// @formatter:off
	@Operation(operationId = "instructionInputResponseTransformDelete",
			summary = "Delete a response transform",
			description = """
					Delete a response transform.
					""" + InstructionInputApiDocs.TRANSFORM_DELETE_NOTE + "\n\n"
					+ InstructionInputApiDocs.SAVED_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "Response Transform delete",
					url = UserApiDocs.INSTRUCTION_INPUT_API_URL + "#response-transform-delete"))
	@ApiResponse(responseCode = "200", description = "The transform was deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(value = "/response-transforms/{transformId}", method = RequestMethod.DELETE)
	public Result<Void> deleteResponseTransformConfiguration(
			@Parameter(description = "The ID of the transform to delete.",
					example = "1") @PathVariable Long transformId) {
		UserLongCompositePK id = new UserLongCompositePK(getCurrentActorUserId(), transformId);
		userInstructionInputBiz.deleteConfiguration(id, ResponseTransformConfiguration.class);
		return success();
	}

	/**
	 * List endpoints.
	 *
	 * @param filter
	 *        the search criteria
	 * @return the matching endpoints
	 */
	// @formatter:off
	@Operation(operationId = "instructionInputEndpointList",
			summary = "List endpoints",
			description = """
					List the endpoints of the account that match optional search criteria, sorted by ID.""",
			externalDocs = @ExternalDocumentation(description = "Endpoint list",
					url = UserApiDocs.INSTRUCTION_INPUT_API_URL + "#endpoint-list"),
			parameters = {
					@Parameter(name = "filter", description = "The search criteria.",
							schema = @Schema(implementation = InstructionInputEndpointFindParameters.class),
							style = ParameterStyle.FORM, explode = Explode.TRUE) })
	@ApiResponse(responseCode = "200", description = "The matching endpoints.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "list", summary = "One endpoint",
					value = InstructionInputApiExamples.ENDPOINT_LIST)))
	// @formatter:on
	@RequestMapping(value = "/endpoints", method = RequestMethod.GET)
	public Result<FilterResults<EndpointConfiguration, UserUuidPK>> listEndpointConfigurations(
			BasicFilter filter) {
		FilterResults<EndpointConfiguration, UserUuidPK> result = userInstructionInputBiz
				.configurationsForUser(getCurrentActorUserId(), filter, EndpointConfiguration.class);
		return success(result);
	}

	/**
	 * Create an endpoint.
	 *
	 * @param input
	 *        the endpoint to create
	 * @return the created endpoint
	 */
	// @formatter:off
	@Operation(operationId = "instructionInputEndpointCreate",
			summary = "Create an endpoint",
			description = """
					Create an endpoint. Its ID is part of the URL to post messages to, that the [instruction
					input guide](""" + UserApiDocs.INSTRUCTION_INPUT_GUIDE_URL + """
					#posting-data) describes. To post messages to it, authorize a credential for it.
					""" + InstructionInputApiDocs.ENDPOINT_NODES_NOTE + """


					A transform that the account does not have gets a `422` response, with the code
					`DAO.00105`.

					""" + InstructionInputApiDocs.ENDPOINT_POLICY_NOTE + "\n"
					+ InstructionInputApiDocs.ENDPOINT_NODES_METADATA_NOTE,
			externalDocs = @ExternalDocumentation(description = "Endpoint create",
					url = UserApiDocs.INSTRUCTION_INPUT_API_URL + "#endpoint-create"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "endpoint", summary = "An endpoint for one node",
							value = InstructionInputApiExamples.ENDPOINT_INPUT)))
	@ApiResponse(responseCode = "201", description = "The created endpoint, with its ID.",
			useReturnTypeSchema = true,
			headers = @Header(name = "Location", description = "The path of the created endpoint.",
					schema = @Schema(type = "string",
							example = "/solaruser/api/v1/sec/user/inin/endpoints/"
									+ InstructionInputApiDocs.ENDPOINT_ID_EXAMPLE)),
			content = @Content(examples = @ExampleObject(name = "endpoint", summary = "An endpoint",
					value = InstructionInputApiExamples.ENDPOINT)))
	// @formatter:on
	@RequestMapping(value = "/endpoints", method = RequestMethod.POST)
	public ResponseEntity<Result<EndpointConfiguration>> createEndpointConfiguration(
			@Valid @RequestBody EndpointConfigurationInput input) {
		UserUuidPK id = UserUuidPK.unassignedUuidKey(getCurrentActorUserId());
		EndpointConfiguration result = userInstructionInputBiz.saveConfiguration(id, input);
		URI loc = uriWithoutHost(fromMethodCall(on(UserInstructionInputController.class)
				.getEndpointConfiguration(result.getEndpointId())));
		return ResponseEntity.created(loc).body(success(result));
	}

	/**
	 * Get an endpoint.
	 *
	 * @param endpointId
	 *        the ID of the endpoint to get
	 * @return the endpoint
	 */
	// @formatter:off
	@Operation(operationId = "instructionInputEndpointView",
			summary = "View an endpoint",
			description = """
					View an endpoint.
					""" + InstructionInputApiDocs.UNKNOWN_ENDPOINT_NOTE,
			externalDocs = @ExternalDocumentation(description = "Endpoint view",
					url = UserApiDocs.INSTRUCTION_INPUT_API_URL + "#endpoint-view"))
	@ApiResponse(responseCode = "200", description = "The endpoint.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "endpoint", summary = "An endpoint",
					value = InstructionInputApiExamples.ENDPOINT)))
	// @formatter:on
	@RequestMapping(value = "/endpoints/{endpointId}", method = RequestMethod.GET)
	public Result<EndpointConfiguration> getEndpointConfiguration(@Parameter(
			description = "The ID of the endpoint to view.",
			example = InstructionInputApiDocs.ENDPOINT_ID_EXAMPLE) @PathVariable UUID endpointId) {
		UserUuidPK id = new UserUuidPK(getCurrentActorUserId(), endpointId);
		return success(userInstructionInputBiz.configurationForId(id, EndpointConfiguration.class));
	}

	/**
	 * Update an endpoint.
	 *
	 * @param endpointId
	 *        the ID of the endpoint to update
	 * @param input
	 *        the endpoint to save
	 * @return the saved endpoint
	 */
	// @formatter:off
	@Operation(operationId = "instructionInputEndpointUpdate",
			summary = "Update an endpoint",
			description = """
					Replace the settings of an endpoint with the complete ones given. The ID does not change.
					""" + InstructionInputApiDocs.UNKNOWN_ENDPOINT_NOTE + "\n"
					+ InstructionInputApiDocs.ENDPOINT_NODES_NOTE + "\n\n"
					+ InstructionInputApiDocs.ENDPOINT_POLICY_NOTE + "\n"
					+ InstructionInputApiDocs.ENDPOINT_NODES_METADATA_NOTE + "\n\n" + UserApiDocs.SAVED_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "Endpoint update",
					url = UserApiDocs.INSTRUCTION_INPUT_API_URL + "#endpoint-update"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "endpoint", summary = "An endpoint for one node",
							value = InstructionInputApiExamples.ENDPOINT_INPUT)))
	@ApiResponse(responseCode = "200", description = "The saved endpoint.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "endpoint", summary = "An endpoint",
					value = InstructionInputApiExamples.ENDPOINT)))
	// @formatter:on
	@RequestMapping(value = "/endpoints/{endpointId}", method = RequestMethod.PUT)
	public Result<EndpointConfiguration> updateEndpointConfiguration(
			@Parameter(description = "The ID of the endpoint to update.",
					example = InstructionInputApiDocs.ENDPOINT_ID_EXAMPLE) @PathVariable UUID endpointId,
			@Valid @RequestBody EndpointConfigurationInput input) {
		UserUuidPK id = new UserUuidPK(getCurrentActorUserId(), endpointId);
		EndpointConfiguration result = userInstructionInputBiz.saveConfiguration(id, input);
		return success(result);
	}

	/**
	 * Update the enabled status of an endpoint.
	 *
	 * @param endpointId
	 *        the ID of the endpoint to update
	 * @param enabled
	 *        the enabled status to set
	 * @return an empty result
	 */
	// @formatter:off
	@Operation(operationId = "instructionInputEndpointEnable",
			summary = "Enable or disable an endpoint",
			description = """
					Enable or disable an endpoint.
					""" + InstructionInputApiDocs.UNKNOWN_ENDPOINT_NOTE + "\n\n"
					+ UserApiDocs.SAVED_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "Endpoint update enabled",
					url = UserApiDocs.INSTRUCTION_INPUT_API_URL + "#endpoint-update-enabled"))
	@ApiResponse(responseCode = "200", description = "The endpoint was updated.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(value = "/endpoints/{endpointId}/enabled/{enabled}", method = RequestMethod.POST)
	public Result<Void> enableEndpointConfiguration(
			@Parameter(description = "The ID of the endpoint to update.",
					example = InstructionInputApiDocs.ENDPOINT_ID_EXAMPLE) @PathVariable UUID endpointId,
			@Parameter(description = "`true` to enable, or `false` to disable.",
					example = "true") @PathVariable boolean enabled) {
		UserUuidPK id = new UserUuidPK(getCurrentActorUserId(), endpointId);
		userInstructionInputBiz.enableConfiguration(id, enabled, EndpointConfiguration.class);
		return success();
	}

	/**
	 * Delete an endpoint.
	 *
	 * @param endpointId
	 *        the ID of the endpoint to delete
	 * @return an empty result
	 */
	// @formatter:off
	@Operation(operationId = "instructionInputEndpointDelete",
			summary = "Delete an endpoint",
			description = """
					Delete an endpoint, with its authorizations. An endpoint that does not exist is ignored. The
					instructions that were posted to it are kept.

					""" + UserApiDocs.SAVED_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "Endpoint delete",
					url = UserApiDocs.INSTRUCTION_INPUT_API_URL + "#endpoint-delete"))
	@ApiResponse(responseCode = "200", description = "The endpoint was deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(value = "/endpoints/{endpointId}", method = RequestMethod.DELETE)
	public Result<Void> deleteEndpointConfiguration(@Parameter(
			description = "The ID of the endpoint to delete.",
			example = InstructionInputApiDocs.ENDPOINT_ID_EXAMPLE) @PathVariable UUID endpointId) {
		UserUuidPK id = new UserUuidPK(getCurrentActorUserId(), endpointId);
		userInstructionInputBiz.deleteConfiguration(id, EndpointConfiguration.class);
		return success();
	}

	/**
	 * Preview transform input DTO.
	 *
	 * @param contentType
	 *        the content type of the data
	 * @param data
	 *        the data
	 * @param query
	 *        the query string to simulate
	 * @param parameters
	 *        the parameters to pass to the transforms
	 * @param instructionResults
	 *        the instruction results to pass to the response transform
	 */
	// @formatter:off
	@SuppressWarnings("MultipleNullnessAnnotations")
	@Schema(name = "InstructionInputEndpointPreviewInput",
			description = "A message to convert, with the results of the instructions.")
	public record PreviewTransformInput(
			@Schema(description = "The content type of the data.", example = "application/json")
			@NotBlank
			@JsonProperty("contentType") @Nullable String contentType,

			@Schema(description = "The message to convert, as text, up to 8 KB.",
					example = "{\"watts\":1500}")
			@NotNull
			@JsonProperty("data") @Nullable String data,

			@Schema(description = """
					The query parameters of the posted request, as they would be added to the URL. If the
					endpoint has no nodes, a `nodeIds` that is not a comma-delimited list of node IDs gets
					a `422` response.""",
					example = "model=A1")
			@JsonProperty("query") @Nullable String query,

			@Schema(description = """
					Other parameters to give the transforms. They replace query parameters with the same
					name.""",
					example = "{\"model\":\"A1\"}")
			@JsonProperty(value = "parameters",
					required = false) @Nullable Map<String, @Nullable Object> parameters,

			@Schema(description = """
					The results to give the response transform, one for each instruction. The first result
					is for the first of the `instructions` in the response, and so on, so instructions for
					the same node can have different results. An instruction without a result has the state
					`Unknown`: use an empty object to leave one out.""")
			@JsonProperty(value = "instructionResults",
					required = false) @Nullable List<@Nullable TransformInstructionResults> instructionResults) {
	// @formatter:on

		@SuppressWarnings("MixedMutabilityReturnType")
		private Map<String, String> queryParameters() {
			if ( query != null && !query.isBlank() ) {
				try {
					URI uri = new URI("http://localhost/?" + query);
					var qMap = UriComponentsBuilder.fromUri(uri).build(true).getQueryParams();
					if ( !qMap.isEmpty() ) {
						Map<String, String> decoded = new HashMap<>(qMap.size());
						for ( Entry<String, List<String>> entry : qMap.entrySet() ) {
							List<String> vals = entry.getValue();
							if ( vals != null && !vals.isEmpty() ) {
								decoded.put(entry.getKey(),
										URLDecoder.decode(vals.getFirst(), StandardCharsets.UTF_8));
							}
						}
						return decoded;
					}
				} catch ( URISyntaxException e ) {
					// ignore
				}
			}
			return Map.of();
		}

	}

	/**
	 * Preview the transforms of an endpoint.
	 *
	 * @param endpointId
	 *        the ID of the endpoint to preview
	 * @param previewInput
	 *        the data and instruction results
	 * @return the preview result
	 * @throws IOException
	 *         if an IO error occurs
	 */
	// @formatter:off
	@Operation(operationId = "instructionInputEndpointPreview",
			summary = "Preview an endpoint",
			description = """
					Convert a message with the transforms of an endpoint, to see the instructions and the response
					that it gives.
					""" + InstructionInputApiDocs.PREVIEW_NOTE + "\n\n" + InstructionInputApiDocs.PREVIEW_DATA_NOTE + "\n\n"
					+ InstructionInputApiDocs.UNKNOWN_ENDPOINT_NOTE,
			externalDocs = @ExternalDocumentation(description = "Endpoint preview",
					url = UserApiDocs.INSTRUCTION_INPUT_API_URL + "#endpoint-preview"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "preview", summary = "A JSON message with a query parameter, and the results of two instructions",
							value = InstructionInputApiExamples.PREVIEW_INPUT)))
	@ApiResponse(responseCode = "200", description = "The result of the preview.",
			useReturnTypeSchema = true,
			content = @Content(examples = {
					@ExampleObject(name = "preview", summary = "A converted message",
							value = InstructionInputApiExamples.PREVIEW),
					@ExampleObject(name = "error", summary = "Data that is not valid",
							value = InstructionInputApiExamples.PREVIEW_ERROR) }))
	// @formatter:on
	@RequestMapping(value = "/endpoints/{endpointId}/preview", method = RequestMethod.POST,
			consumes = MediaType.APPLICATION_JSON_VALUE)
	public Result<TransformOutput> previewEndpointTransform(
			@Parameter(description = "The ID of the endpoint to preview.",
					example = InstructionInputApiDocs.ENDPOINT_ID_EXAMPLE) @PathVariable UUID endpointId,
			@Valid @RequestBody PreviewTransformInput previewInput) throws IOException {
		UserUuidPK id = new UserUuidPK(getCurrentActorUserId(), endpointId);

		MediaType mediaType = MediaType.parseMediaType(previewInput.contentType());
		Charset encoding = (mediaType.getCharset() != null ? mediaType.getCharset()
				: StandardCharsets.UTF_8);
		// read all data first, so data that is too long is an error like it is when posted to an
		// endpoint, and not a transform message
		InputStream input = new ByteArrayInputStream(
				FileCopyUtils.copyToByteArray(maxUploadSizeExceededInputStream(
						new ByteArrayInputStream(previewInput.data().getBytes(encoding)),
						maxInstructionInputLength)));

		Map<String, Object> parameters = null;
		Map<String, String> queryParameters = previewInput.queryParameters();
		if ( !queryParameters.isEmpty() ) {
			parameters = new HashMap<>(8);
			parameters.putAll(queryParameters);
		}
		if ( previewInput.parameters() != null ) {
			if ( parameters == null ) {
				parameters = new HashMap<>(8);
			}
			for ( Entry<String, @Nullable Object> e : previewInput.parameters().entrySet() ) {
				if ( e.getValue() != null ) {
					parameters.put(e.getKey(), e.getValue());
				}
			}
		}

		var result = userInstructionInputBiz.previewTransform(id, mediaType, input, mediaType,
				previewInput.instructionResults(), parameters);

		return success(result);
	}

	/**
	 * List endpoint authorizations.
	 *
	 * @param filter
	 *        the search criteria
	 * @return the matching authorizations
	 */
	// @formatter:off
	@Operation(operationId = "instructionInputEndpointAuthorizationList",
			summary = "List endpoint authorizations",
			description = """
					List the authorizations of the account that match optional search criteria, sorted by endpoint
					ID and credential ID.""",
			externalDocs = @ExternalDocumentation(description = "Endpoint Authorization list",
					url = UserApiDocs.INSTRUCTION_INPUT_API_URL + "#endpoint-authorization-list"),
			parameters = {
					@Parameter(name = "filter", description = "The search criteria.",
							schema = @Schema(implementation = InstructionInputEndpointAuthorizationFindParameters.class),
							style = ParameterStyle.FORM, explode = Explode.TRUE) })
	@ApiResponse(responseCode = "200", description = "The matching authorizations.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "list", summary = "One authorization",
					value = InstructionInputApiExamples.ENDPOINT_AUTHORIZATION_LIST)))
	// @formatter:on
	@RequestMapping(value = "/endpoints/auths", method = RequestMethod.GET)
	public Result<FilterResults<EndpointAuthConfiguration, UserUuidLongCompositePK>> listEndpointAuthConfigurations(
			BasicFilter filter) {
		FilterResults<EndpointAuthConfiguration, UserUuidLongCompositePK> result = userInstructionInputBiz
				.configurationsForUser(getCurrentActorUserId(), filter, EndpointAuthConfiguration.class);
		return success(result);
	}

	/**
	 * Create or update an endpoint authorization.
	 *
	 * @param endpointId
	 *        the ID of the endpoint
	 * @param credentialId
	 *        the ID of the credential
	 * @param input
	 *        the authorization to save
	 * @return the saved authorization
	 */
	// @formatter:off
	@Operation(operationId = "instructionInputEndpointAuthorizationSave",
			summary = "Save an endpoint authorization",
			description = """
					Authorize a credential to post messages to an endpoint, or update that authorization. An endpoint
					can have any number of credentials, and a credential any number of endpoints. A post is only
					accepted if the endpoint, the credential, and the authorization are all enabled.

					An endpoint or credential that the account does not have gets a `422` response, with the code
					`DAO.00105`.

					""" + InstructionInputApiDocs.ENDPOINT_AUTHORIZATION_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "Endpoint Authorization save",
					url = UserApiDocs.INSTRUCTION_INPUT_API_URL + "#endpoint-authorization-save"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "authorization", summary = "An enabled authorization",
							value = InstructionInputApiExamples.ENDPOINT_AUTHORIZATION_INPUT)))
	@ApiResponse(responseCode = "201", description = "The saved authorization, whether it is new or not.",
			useReturnTypeSchema = true,
			headers = @Header(name = "Location", description = "The path of the authorization.",
					schema = @Schema(type = "string",
							example = "/solaruser/api/v1/sec/user/inin/endpoints/"
									+ InstructionInputApiDocs.ENDPOINT_ID_EXAMPLE + "/auths/1")),
			content = @Content(examples = @ExampleObject(name = "authorization", summary = "An authorization",
					value = InstructionInputApiExamples.ENDPOINT_AUTHORIZATION)))
	// @formatter:on
	@RequestMapping(value = "/endpoints/{endpointId}/auths/{credentialId}", method = RequestMethod.PUT)
	public ResponseEntity<Result<EndpointAuthConfiguration>> createEndpointAuthConfiguration(
			@Parameter(description = "The ID of the endpoint.",
					example = InstructionInputApiDocs.ENDPOINT_ID_EXAMPLE) @PathVariable UUID endpointId,
			@Parameter(description = "The ID of the credential.",
					example = "1") @PathVariable Long credentialId,
			@Valid @RequestBody EndpointAuthConfigurationInput input) {
		UserUuidLongCompositePK id = new UserUuidLongCompositePK(getCurrentActorUserId(), endpointId,
				credentialId);
		EndpointAuthConfiguration result = userInstructionInputBiz.saveConfiguration(id, input);
		URI loc = uriWithoutHost(fromMethodCall(on(UserInstructionInputController.class)
				.getEndpointAuthConfiguration(endpointId, credentialId)));
		return ResponseEntity.created(loc).body(success(result));
	}

	/**
	 * Get an endpoint authorization.
	 *
	 * @param endpointId
	 *        the ID of the endpoint
	 * @param credentialId
	 *        the ID of the credential
	 * @return the authorization
	 */
	// @formatter:off
	@Operation(operationId = "instructionInputEndpointAuthorizationView",
			summary = "View an endpoint authorization",
			description = """
					View the authorization of a credential for an endpoint.
					""" + InstructionInputApiDocs.UNKNOWN_AUTHORIZATION_NOTE,
			externalDocs = @ExternalDocumentation(description = "Endpoint Authorization view",
					url = UserApiDocs.INSTRUCTION_INPUT_API_URL + "#endpoint-authorization-view"))
	@ApiResponse(responseCode = "200", description = "The authorization.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "authorization", summary = "An authorization",
					value = InstructionInputApiExamples.ENDPOINT_AUTHORIZATION)))
	// @formatter:on
	@RequestMapping(value = "/endpoints/{endpointId}/auths/{credentialId}", method = RequestMethod.GET)
	public Result<EndpointAuthConfiguration> getEndpointAuthConfiguration(
			@Parameter(description = "The ID of the endpoint.",
					example = InstructionInputApiDocs.ENDPOINT_ID_EXAMPLE) @PathVariable UUID endpointId,
			@Parameter(description = "The ID of the credential.",
					example = "1") @PathVariable Long credentialId) {
		UserUuidLongCompositePK id = new UserUuidLongCompositePK(getCurrentActorUserId(), endpointId,
				credentialId);
		return success(userInstructionInputBiz.configurationForId(id, EndpointAuthConfiguration.class));
	}

	/**
	 * Update the enabled status of an endpoint authorization.
	 *
	 * @param endpointId
	 *        the ID of the endpoint
	 * @param credentialId
	 *        the ID of the credential
	 * @param enabled
	 *        the enabled status to set
	 * @return an empty result
	 */
	// @formatter:off
	@Operation(operationId = "instructionInputEndpointAuthorizationEnable",
			summary = "Enable or disable an endpoint authorization",
			description = """
					Enable or disable the authorization of a credential for an endpoint.
					""" + InstructionInputApiDocs.UNKNOWN_AUTHORIZATION_NOTE + "\n\n"
					+ InstructionInputApiDocs.ENDPOINT_AUTHORIZATION_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "Endpoint Authorization update enabled",
					url = UserApiDocs.INSTRUCTION_INPUT_API_URL + "#endpoint-authorization-update-enabled"))
	@ApiResponse(responseCode = "200", description = "The authorization was updated.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(value = "/endpoints/{endpointId}/auths/{credentialId}/enabled/{enabled}",
			method = RequestMethod.POST)
	public Result<Void> enableEndpointAuthConfiguration(
			@Parameter(description = "The ID of the endpoint.",
					example = InstructionInputApiDocs.ENDPOINT_ID_EXAMPLE) @PathVariable UUID endpointId,
			@Parameter(description = "The ID of the credential.",
					example = "1") @PathVariable Long credentialId,
			@Parameter(description = "`true` to enable, or `false` to disable.",
					example = "true") @PathVariable boolean enabled) {
		UserUuidLongCompositePK id = new UserUuidLongCompositePK(getCurrentActorUserId(), endpointId,
				credentialId);
		userInstructionInputBiz.enableConfiguration(id, enabled, EndpointAuthConfiguration.class);
		return success();
	}

	/**
	 * Delete an endpoint authorization.
	 *
	 * @param endpointId
	 *        the ID of the endpoint
	 * @param credentialId
	 *        the ID of the credential
	 * @return an empty result
	 */
	// @formatter:off
	@Operation(operationId = "instructionInputEndpointAuthorizationDelete",
			summary = "Delete an endpoint authorization",
			description = """
					Delete the authorization of a credential for an endpoint. The endpoint and the credential are
					kept. An authorization that does not exist is ignored.

					""" + InstructionInputApiDocs.ENDPOINT_AUTHORIZATION_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "Endpoint Authorization delete",
					url = UserApiDocs.INSTRUCTION_INPUT_API_URL + "#endpoint-authorization-delete"))
	@ApiResponse(responseCode = "200", description = "The authorization was deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(value = "/endpoints/{endpointId}/auths/{credentialId}",
			method = RequestMethod.DELETE)
	public Result<Void> deleteEndpointAuthConfiguration(
			@Parameter(description = "The ID of the endpoint.",
					example = InstructionInputApiDocs.ENDPOINT_ID_EXAMPLE) @PathVariable UUID endpointId,
			@Parameter(description = "The ID of the credential.",
					example = "1") @PathVariable Long credentialId) {
		UserUuidLongCompositePK id = new UserUuidLongCompositePK(getCurrentActorUserId(), endpointId,
				credentialId);
		userInstructionInputBiz.deleteConfiguration(id, EndpointAuthConfiguration.class);
		return success();
	}

}
