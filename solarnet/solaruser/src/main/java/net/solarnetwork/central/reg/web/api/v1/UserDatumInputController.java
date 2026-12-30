/* ==================================================================
 * UserDatumInputController.java - 25/02/2024 7:06:49 am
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
import java.util.zip.GZIPInputStream;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.FileCopyUtils;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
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
import net.solarnetwork.central.din.config.SolarNetDatumInputConfiguration;
import net.solarnetwork.central.din.dao.BasicFilter;
import net.solarnetwork.central.din.domain.CredentialConfiguration;
import net.solarnetwork.central.din.domain.EndpointAuthConfiguration;
import net.solarnetwork.central.din.domain.EndpointConfiguration;
import net.solarnetwork.central.din.domain.TransformConfiguration;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.domain.UserUuidLongCompositePK;
import net.solarnetwork.central.domain.UserUuidPK;
import net.solarnetwork.central.reg.web.domain.ConfigurableServiceInfoListResultResponse;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;
import net.solarnetwork.central.reg.web.domain.din.DatumInputApiDocs;
import net.solarnetwork.central.reg.web.domain.din.DatumInputApiExamples;
import net.solarnetwork.central.reg.web.domain.din.DatumInputCredentialFindParameters;
import net.solarnetwork.central.reg.web.domain.din.DatumInputEndpointAuthorizationFindParameters;
import net.solarnetwork.central.reg.web.domain.din.DatumInputEndpointFindParameters;
import net.solarnetwork.central.reg.web.domain.din.DatumInputTransformFindParameters;
import net.solarnetwork.central.user.din.biz.UserDatumInputBiz;
import net.solarnetwork.central.user.din.domain.CredentialConfigurationInput;
import net.solarnetwork.central.user.din.domain.EndpointAuthConfigurationInput;
import net.solarnetwork.central.user.din.domain.EndpointConfigurationInput;
import net.solarnetwork.central.user.din.domain.TransformConfigurationInput;
import net.solarnetwork.central.user.din.domain.TransformOutput;
import net.solarnetwork.central.web.GlobalExceptionRestController;
import net.solarnetwork.central.web.domain.ApiExamples;
import net.solarnetwork.central.web.domain.ResultResponse;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.domain.LocalizedServiceInfo;
import net.solarnetwork.domain.Result;

/**
 * Web service API for DIN management.
 *
 * @author matt
 * @version 1.3
 */
@Profile(SolarNetDatumInputConfiguration.DATUM_INPUT)
@GlobalExceptionRestController
@RestController("v1DatumInputController")
@RequestMapping(value = { "/api/v1/sec/user/din", "/u/sec/din" })
// @formatter:off
@Tag(name = "datum-input", description = """
		Methods to manage Datum Input Endpoints (DIN): URLs that devices and other systems can post
		their own data to, for SolarNetwork to save as datum.

		- An **endpoint** has the ID to use in the URL, and the node and source ID to save datum with.
		- A **transform** converts the posted data to datum. Endpoints can share one.
		- A **credential** is a username and password to post data with.
		- An **authorization** allows a credential to post to an endpoint.

		It can take up to 10 minutes before a change is used for posted data.

		The account needs the `ROLE_DATUM_INPUT` authority for these methods, which SolarNetwork
		grants on request. Without it, they get a `403` response.""",
		externalDocs = @ExternalDocumentation(description = "Datum input guide",
				url = UserApiDocs.DATUM_INPUT_GUIDE_URL))
// @formatter:on
public class UserDatumInputController {

	private final UserDatumInputBiz userDatumInputBiz;
	private final long maxDatumInputLength;

	/**
	 * Constructor.
	 *
	 * @param userDatumInputBiz
	 *        the service
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public UserDatumInputController(UserDatumInputBiz userDatumInputBiz,
			@Value("${app.din.max-datum-input-length}") long maxDatumInputLength) {
		super();
		this.userDatumInputBiz = requireNonNullArgument(userDatumInputBiz, "userDatumInputBiz");
		this.maxDatumInputLength = maxDatumInputLength;
	}

	/**
	 * List the available transform services.
	 *
	 * @param locale
	 *        the desired locale
	 * @return the services
	 */
	// @formatter:off
	@Operation(operationId = "datumInputTransformServiceList",
			summary = "List transform services",
			description = """
					List the services that can convert posted data to datum, with the settings of each. At the
					moment there is one, that uses an XSLT stylesheet. The names and descriptions are in the
					language of the `Accept-Language` header, if a translation is available.""",
			externalDocs = @ExternalDocumentation(description = "Transform service list",
					url = UserApiDocs.DATUM_INPUT_API_URL + "#transform-service-list"))
	@ApiResponse(responseCode = "200", description = "The transform services.", content = {
			@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					schema = @Schema(implementation = ConfigurableServiceInfoListResultResponse.class),
					examples = @ExampleObject(name = "list", summary = "The transform services",
							value = DatumInputApiExamples.TRANSFORM_SERVICES)),
			@Content(mediaType = MediaType.APPLICATION_CBOR_VALUE,
					schema = @Schema(implementation = ConfigurableServiceInfoListResultResponse.class)) })
	// @formatter:on
	@RequestMapping(value = "/services/transform", method = RequestMethod.GET)
	public Result<Iterable<LocalizedServiceInfo>> availableTransformServices(Locale locale) {
		Iterable<LocalizedServiceInfo> result = userDatumInputBiz.availableTransformServices(locale);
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
	@Operation(operationId = "datumInputCredentialList",
			summary = "List credentials",
			description = """
					List the credentials of the account that match optional search criteria, sorted by ID.""",
			externalDocs = @ExternalDocumentation(description = "Credential list",
					url = UserApiDocs.DATUM_INPUT_API_URL + "#credential-list"),
			parameters = {
					@Parameter(name = "filter", description = "The search criteria.",
							schema = @Schema(implementation = DatumInputCredentialFindParameters.class),
							style = ParameterStyle.FORM, explode = Explode.TRUE) })
	@ApiResponse(responseCode = "200", description = "The matching credentials.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "list", summary = "One credential",
					value = DatumInputApiExamples.CREDENTIAL_LIST)))
	// @formatter:on
	@RequestMapping(value = "/credentials", method = RequestMethod.GET)
	public Result<FilterResults<CredentialConfiguration, UserLongCompositePK>> listCredentialConfigurations(
			BasicFilter filter) {
		FilterResults<CredentialConfiguration, UserLongCompositePK> result = userDatumInputBiz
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
	@Operation(operationId = "datumInputCredentialCreate",
			summary = "Create a credential",
			description = """
					Create a credential: a username and password. To post data with it, authorize it for one or
					more endpoints. A username that the account already has gets a `422` response, with the code
					`DAO.00101`.""",
			externalDocs = @ExternalDocumentation(description = "Credential create",
					url = UserApiDocs.DATUM_INPUT_API_URL + "#credential-create"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "credential", summary = "A credential that expires",
							value = DatumInputApiExamples.CREDENTIAL_INPUT)))
	@ApiResponse(responseCode = "201", description = "The created credential, with its ID.",
			useReturnTypeSchema = true,
			headers = @Header(name = "Location", description = "The path of the created credential.",
					schema = @Schema(type = "string",
							example = "/solaruser/api/v1/sec/user/din/credentials/1")),
			content = @Content(examples = @ExampleObject(name = "credential", summary = "A credential",
					value = DatumInputApiExamples.CREDENTIAL)))
	// @formatter:on
	@RequestMapping(value = "/credentials", method = RequestMethod.POST)
	public ResponseEntity<Result<CredentialConfiguration>> createCredentialConfiguration(
			@Valid @RequestBody CredentialConfigurationInput input) {
		UserLongCompositePK id = UserLongCompositePK.unassignedEntityIdKey(getCurrentActorUserId());
		CredentialConfiguration result = userDatumInputBiz.saveConfiguration(id, input);
		URI loc = uriWithoutHost(fromMethodCall(on(UserDatumInputController.class)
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
	@Operation(operationId = "datumInputCredentialView",
			summary = "View a credential",
			description = """
					View a credential. The password is never given.
					""" + DatumInputApiDocs.UNKNOWN_CREDENTIAL_NOTE,
			externalDocs = @ExternalDocumentation(description = "Credential view",
					url = UserApiDocs.DATUM_INPUT_API_URL + "#credential-view"))
	@ApiResponse(responseCode = "200", description = "The credential.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "credential", summary = "A credential",
					value = DatumInputApiExamples.CREDENTIAL)))
	// @formatter:on
	@RequestMapping(value = "/credentials/{credentialId}", method = RequestMethod.GET)
	public Result<CredentialConfiguration> getCredentialConfiguration(
			@Parameter(description = "The ID of the credential to view.",
					example = "1") @PathVariable Long credentialId) {
		UserLongCompositePK id = new UserLongCompositePK(getCurrentActorUserId(), credentialId);
		return success(userDatumInputBiz.configurationForId(id, CredentialConfiguration.class));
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
	@Operation(operationId = "datumInputCredentialUpdate",
			summary = "Update a credential",
			description = """
					Replace a credential with the complete one given. Without a `password` the saved one is
					kept.
					""" + DatumInputApiDocs.UNKNOWN_CREDENTIAL_NOTE + "\n\n"
					+ DatumInputApiDocs.SAVED_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "Credential update",
					url = UserApiDocs.DATUM_INPUT_API_URL + "#credential-update"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "credential", summary = "A credential that expires",
							value = DatumInputApiExamples.CREDENTIAL_INPUT)))
	@ApiResponse(responseCode = "200", description = "The saved credential.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "credential", summary = "A credential",
					value = DatumInputApiExamples.CREDENTIAL)))
	// @formatter:on
	@RequestMapping(value = "/credentials/{credentialId}", method = RequestMethod.PUT)
	public Result<CredentialConfiguration> updateCredentialConfiguration(
			@Parameter(description = "The ID of the credential to update.",
					example = "1") @PathVariable Long credentialId,
			@Valid @RequestBody CredentialConfigurationInput input) {
		UserLongCompositePK id = new UserLongCompositePK(getCurrentActorUserId(), credentialId);
		CredentialConfiguration result = userDatumInputBiz.saveConfiguration(id, input);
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
	@Operation(operationId = "datumInputCredentialEnable",
			summary = "Enable or disable a credential",
			description = """
					Enable or disable a credential, for all endpoints that it is authorized for.
					""" + DatumInputApiDocs.UNKNOWN_CREDENTIAL_NOTE + "\n\n"
					+ DatumInputApiDocs.SAVED_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "Credential update enabled",
					url = UserApiDocs.DATUM_INPUT_API_URL + "#credential-update-enabled"))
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
		userDatumInputBiz.enableConfiguration(id, enabled, CredentialConfiguration.class);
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
	@Operation(operationId = "datumInputCredentialDelete",
			summary = "Delete a credential",
			description = """
					Delete a credential, with its authorizations for endpoints. A credential that does not exist
					is ignored.

					""" + DatumInputApiDocs.SAVED_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "Credential delete",
					url = UserApiDocs.DATUM_INPUT_API_URL + "#credential-delete"))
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
		userDatumInputBiz.deleteConfiguration(id, CredentialConfiguration.class);
		return success();
	}

	/**
	 * List transforms.
	 *
	 * @param filter
	 *        the search criteria
	 * @return the matching transforms
	 */
	// @formatter:off
	@Operation(operationId = "datumInputTransformList",
			summary = "List transforms",
			description = """
					List the transforms of the account that match optional search criteria, sorted by ID.""",
			externalDocs = @ExternalDocumentation(description = "Transform list",
					url = UserApiDocs.DATUM_INPUT_API_URL + "#transform-list"),
			parameters = {
					@Parameter(name = "filter", description = "The search criteria.",
							schema = @Schema(implementation = DatumInputTransformFindParameters.class),
							style = ParameterStyle.FORM, explode = Explode.TRUE) })
	@ApiResponse(responseCode = "200", description = "The matching transforms.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "list", summary = "One transform",
					value = DatumInputApiExamples.TRANSFORM_LIST)))
	// @formatter:on
	@RequestMapping(value = "/transforms", method = RequestMethod.GET)
	public Result<FilterResults<TransformConfiguration, UserLongCompositePK>> listTransformConfigurations(
			BasicFilter filter) {
		FilterResults<TransformConfiguration, UserLongCompositePK> result = userDatumInputBiz
				.configurationsForUser(getCurrentActorUserId(), filter, TransformConfiguration.class);
		return success(result);
	}

	/**
	 * Create a transform.
	 *
	 * @param input
	 *        the transform to create
	 * @return the created transform
	 */
	// @formatter:off
	@Operation(operationId = "datumInputTransformCreate",
			summary = "Create a transform",
			description = """
					Create a transform. The [datum input guide](""" + UserApiDocs.DATUM_INPUT_GUIDE_URL + """
					#xslt-transform-service) describes the JSON that an XSLT stylesheet must make, and the
					parameters it is given.

					""" + DatumInputApiDocs.TRANSFORM_SAVE_NOTE,
			externalDocs = @ExternalDocumentation(description = "Transform create",
					url = UserApiDocs.DATUM_INPUT_API_URL + "#transform-create"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "transform", summary = "Convert JSON like {\"ts\":\"2026-12-30T01:30:00Z\",\"watts\":1500}",
							value = DatumInputApiExamples.TRANSFORM_INPUT)))
	@ApiResponse(responseCode = "201", description = "The created transform, with its ID.",
			useReturnTypeSchema = true,
			headers = @Header(name = "Location", description = "The path of the created transform.",
					schema = @Schema(type = "string",
							example = "/solaruser/api/v1/sec/user/din/transforms/1")),
			content = @Content(examples = @ExampleObject(name = "transform", summary = "A transform",
					value = DatumInputApiExamples.TRANSFORM)))
	// @formatter:on
	@RequestMapping(value = "/transforms", method = RequestMethod.POST)
	public ResponseEntity<Result<TransformConfiguration>> createTransformConfiguration(
			@Valid @RequestBody TransformConfigurationInput input) {
		UserLongCompositePK id = UserLongCompositePK.unassignedEntityIdKey(getCurrentActorUserId());
		TransformConfiguration result = userDatumInputBiz.saveConfiguration(id, input);
		URI loc = uriWithoutHost(fromMethodCall(
				on(UserDatumInputController.class).getTransformConfiguration(result.getTransformId())));
		return ResponseEntity.created(loc).body(success(result));
	}

	/**
	 * Get a transform.
	 *
	 * @param transformId
	 *        the ID of the transform to get
	 * @return the transform
	 */
	// @formatter:off
	@Operation(operationId = "datumInputTransformView",
			summary = "View a transform",
			description = """
					View a transform.
					""" + DatumInputApiDocs.UNKNOWN_TRANSFORM_NOTE,
			externalDocs = @ExternalDocumentation(description = "Transform view",
					url = UserApiDocs.DATUM_INPUT_API_URL + "#transform-view"))
	@ApiResponse(responseCode = "200", description = "The transform.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "transform", summary = "A transform",
					value = DatumInputApiExamples.TRANSFORM)))
	// @formatter:on
	@RequestMapping(value = "/transforms/{transformId}", method = RequestMethod.GET)
	public Result<TransformConfiguration> getTransformConfiguration(
			@Parameter(description = "The ID of the transform to view.",
					example = "1") @PathVariable Long transformId) {
		UserLongCompositePK id = new UserLongCompositePK(getCurrentActorUserId(), transformId);
		return success(userDatumInputBiz.configurationForId(id, TransformConfiguration.class));
	}

	/**
	 * Update a transform.
	 *
	 * @param transformId
	 *        the ID of the transform to update
	 * @param input
	 *        the transform to save
	 * @return the saved transform
	 */
	// @formatter:off
	@Operation(operationId = "datumInputTransformUpdate",
			summary = "Update a transform",
			description = """
					Replace a transform with the complete one given.
					""" + DatumInputApiDocs.UNKNOWN_TRANSFORM_NOTE + "\n" + DatumInputApiDocs.TRANSFORM_SAVE_NOTE + "\n\n"
					+ DatumInputApiDocs.SAVED_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "Transform update",
					url = UserApiDocs.DATUM_INPUT_API_URL + "#transform-update"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "transform", summary = "Convert JSON like {\"ts\":\"2026-12-30T01:30:00Z\",\"watts\":1500}",
							value = DatumInputApiExamples.TRANSFORM_INPUT)))
	@ApiResponse(responseCode = "200", description = "The saved transform.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "transform", summary = "A transform",
					value = DatumInputApiExamples.TRANSFORM)))
	// @formatter:on
	@RequestMapping(value = "/transforms/{transformId}", method = RequestMethod.PUT)
	public Result<TransformConfiguration> updateTransformConfiguration(
			@Parameter(description = "The ID of the transform to update.",
					example = "1") @PathVariable Long transformId,
			@Valid @RequestBody TransformConfigurationInput input) {
		UserLongCompositePK id = new UserLongCompositePK(getCurrentActorUserId(), transformId);
		TransformConfiguration result = userDatumInputBiz.saveConfiguration(id, input);
		return success(result);
	}

	/**
	 * Delete a transform.
	 *
	 * @param transformId
	 *        the ID of the transform to delete
	 * @return an empty result
	 */
	// @formatter:off
	@Operation(operationId = "datumInputTransformDelete",
			summary = "Delete a transform",
			description = """
					Delete a transform. Endpoints that use it are kept, but refuse posts until they are saved with
					another transform. A transform that does not exist is ignored.

					""" + DatumInputApiDocs.SAVED_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "Transform delete",
					url = UserApiDocs.DATUM_INPUT_API_URL + "#transform-delete"))
	@ApiResponse(responseCode = "200", description = "The transform was deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(value = "/transforms/{transformId}", method = RequestMethod.DELETE)
	public Result<Void> deleteTransformConfiguration(
			@Parameter(description = "The ID of the transform to delete.",
					example = "1") @PathVariable Long transformId) {
		UserLongCompositePK id = new UserLongCompositePK(getCurrentActorUserId(), transformId);
		userDatumInputBiz.deleteConfiguration(id, TransformConfiguration.class);
		return success();
	}

	/**
	 * Get the data to preview, with the same limit as for posted data.
	 *
	 * <p>
	 * All the data is read here, so that the request fails if there is too
	 * much, as for posted data, instead of the preview.
	 * </p>
	 *
	 * @param in
	 *        the input, after any decompression
	 * @return the data
	 * @throws org.springframework.web.multipart.MaxUploadSizeExceededException
	 *         if there is too much data
	 * @throws IOException
	 *         if any other IO error occurs
	 */
	private InputStream previewData(InputStream in) throws IOException {
		return new ByteArrayInputStream(FileCopyUtils
				.copyToByteArray(maxUploadSizeExceededInputStream(in, maxDatumInputLength)));
	}

	/**
	 * Preview a transform.
	 *
	 * @param transformId
	 *        the ID of the transform to preview
	 * @param contentType
	 *        the data content type
	 * @param encoding
	 *        the data encoding
	 * @param in
	 *        the data stream
	 * @return the preview result
	 * @throws IOException
	 *         if an IO error occurs
	 */
	// @formatter:off
	@Operation(operationId = "datumInputTransformPreview",
			summary = "Preview a transform",
			description = """
					Convert some data with a transform, to see the datum that it gives.
					""" + DatumInputApiDocs.PREVIEW_NOTE + "\n\n" + DatumInputApiDocs.PREVIEW_DATA_NOTE + "\n\n"
					+ DatumInputApiDocs.UNKNOWN_TRANSFORM_NOTE,
			externalDocs = @ExternalDocumentation(description = "Transform preview",
					url = UserApiDocs.DATUM_INPUT_API_URL + "#transform-preview"),
			requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
					description = "The data to convert, as it would be posted to an endpoint.",
					required = true, content = {
							@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
									schema = @Schema(type = "object",
											additionalProperties = Schema.AdditionalPropertiesValue.TRUE),
									examples = @ExampleObject(name = "json", summary = "JSON data",
											value = DatumInputApiExamples.PREVIEW_DATA)),
							@Content(mediaType = MediaType.TEXT_XML_VALUE,
									schema = @Schema(type = "string"),
									examples = @ExampleObject(name = "xml", summary = "XML data",
											value = DatumInputApiExamples.PREVIEW_XML_DATA)) }))
	@ApiResponse(responseCode = "200", description = "The result of the preview.",
			useReturnTypeSchema = true,
			content = @Content(examples = {
					@ExampleObject(name = "preview", summary = "Converted data",
							value = DatumInputApiExamples.PREVIEW),
					@ExampleObject(name = "error", summary = "Data that is not valid",
							value = DatumInputApiExamples.PREVIEW_ERROR) }))
	// @formatter:on
	@RequestMapping(value = "/transforms/{transformId}/preview", method = RequestMethod.POST)
	public Result<TransformOutput> previewTransform(
			@Parameter(description = "The ID of the transform to preview.",
					example = "1") @PathVariable Long transformId,
			@RequestHeader(value = "Content-Type", required = true) String contentType,
			@Parameter(description = "`gzip`, if the data is compressed with gzip.",
					schema = @Schema(type = "string", allowableValues = "gzip")) @RequestHeader(
							value = "Content-Encoding", required = false) @Nullable String encoding,
			InputStream in) throws IOException {
		return previewEndpointTransform(transformId, null, contentType, encoding, in);
	}

	/**
	 * Preview a transform with the settings of an endpoint.
	 *
	 * @param transformId
	 *        the ID of the transform to preview
	 * @param endpointId
	 *        the ID of the endpoint to use the settings of
	 * @param contentType
	 *        the data content type
	 * @param encoding
	 *        the data encoding
	 * @param in
	 *        the data stream
	 * @return the preview result
	 * @throws IOException
	 *         if an IO error occurs
	 */
	// @formatter:off
	@Operation(operationId = "datumInputTransformEndpointPreview",
			summary = "Preview a transform with an endpoint",
			description = """
					Convert some data with a transform, to see the datum that it gives for an endpoint: with the
					node and source ID of the endpoint, if it has them.
					""" + DatumInputApiDocs.PREVIEW_ENDPOINT_NOTE + "\n" + DatumInputApiDocs.PREVIEW_NOTE + "\n\n"
					+ DatumInputApiDocs.PREVIEW_DATA_NOTE + "\n"
					+ DatumInputApiDocs.ENDPOINT_CONTENT_TYPE_NOTE + "\n\n"
					+ DatumInputApiDocs.UNKNOWN_TRANSFORM_NOTE + "\nThe same is true for the endpoint.",
			externalDocs = @ExternalDocumentation(description = "Transform endpoint preview",
					url = UserApiDocs.DATUM_INPUT_API_URL + "#transform-endpoint-preview"),
			requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(
					description = "The data to convert, as it would be posted to an endpoint.",
					required = true, content = {
							@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
									schema = @Schema(type = "object",
											additionalProperties = Schema.AdditionalPropertiesValue.TRUE),
									examples = @ExampleObject(name = "json", summary = "JSON data",
											value = DatumInputApiExamples.PREVIEW_DATA)),
							@Content(mediaType = MediaType.TEXT_XML_VALUE,
									schema = @Schema(type = "string"),
									examples = @ExampleObject(name = "xml", summary = "XML data",
											value = DatumInputApiExamples.PREVIEW_XML_DATA)) }))
	@ApiResponse(responseCode = "200", description = "The result of the preview.",
			useReturnTypeSchema = true,
			content = @Content(examples = {
					@ExampleObject(name = "preview", summary = "Converted data",
							value = DatumInputApiExamples.PREVIEW_ENDPOINT),
					@ExampleObject(name = "error", summary = "Data that is not valid",
							value = DatumInputApiExamples.PREVIEW_ERROR) }))
	// @formatter:on
	@RequestMapping(value = "/transforms/{transformId}/preview/{endpointId}",
			method = RequestMethod.POST)
	public Result<TransformOutput> previewEndpointTransform(
			@Parameter(description = "The ID of the transform to preview.",
					example = "1") @PathVariable Long transformId,
			@Parameter(description = "The ID of the endpoint to use the settings of.",
					example = DatumInputApiDocs.ENDPOINT_ID_EXAMPLE) @PathVariable UUID endpointId,
			@RequestHeader(value = "Content-Type", required = true) String contentType,
			@Parameter(description = "`gzip`, if the data is compressed with gzip.",
					schema = @Schema(type = "string", allowableValues = "gzip")) @RequestHeader(
							value = "Content-Encoding", required = false) @Nullable String encoding,
			InputStream in) throws IOException {
		UserLongCompositePK id = new UserLongCompositePK(getCurrentActorUserId(), transformId);

		final MediaType mediaType = MediaType.parseMediaType(contentType);

		InputStream input = in;
		if ( encoding != null && encoding.toLowerCase(Locale.ENGLISH).contains("gzip") ) {
			input = new GZIPInputStream(in);
		}

		var result = userDatumInputBiz.previewTransform(id, endpointId, mediaType, previewData(input),
				null);

		return success(result);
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
	 *        the parameters to pass to the transform
	 */
	// @formatter:off
	@SuppressWarnings("MultipleNullnessAnnotations")
	@Schema(name = "DatumInputTransformPreviewInput",
			description = "Data to convert with a transform, with parameters.")
	public record PreviewTransformInput(
			@Schema(description = "The content type of the data.", example = "application/json")
			@NotBlank
			@JsonProperty("contentType") @Nullable String contentType,

			@Schema(description = "The data to convert, as text, up to 8 KB.",
					example = "{\"ts\":\"2026-12-30T01:30:00Z\",\"watts\":1500}")
			@NotNull
			@JsonProperty("data") @Nullable String data,

			@Schema(description = """
					The query parameters of the posted request, as they would be added to the URL.""",
					example = "model=A1")
			@JsonProperty("query") @Nullable String query,

			@Schema(description = """
					Other parameters to give the transform. For an endpoint with
					`previousInputTracking`, use `previous-input` for the previous data, as text.""",
					example = "{\"previous-input\":\"...\"}")
			@JsonProperty(value = "parameters",
					required = false) @Nullable Map<String, @Nullable Object> parameters) {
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
	 * Preview a transform with the settings of an endpoint and parameters.
	 *
	 * @param transformId
	 *        the ID of the transform to preview
	 * @param endpointId
	 *        the ID of the endpoint to use the settings of
	 * @param previewInput
	 *        the data and parameters
	 * @return the preview result
	 * @throws IOException
	 *         if an IO error occurs
	 */
	// @formatter:off
	@Operation(operationId = "datumInputTransformEndpointParametersPreview",
			summary = "Preview a transform with an endpoint and parameters",
			description = """
					Convert some data with a transform, to see the datum that it gives for an endpoint and the
					query parameters of a posted request.
					""" + DatumInputApiDocs.PREVIEW_ENDPOINT_NOTE + "\n" + DatumInputApiDocs.PREVIEW_NOTE + "\n\n"
					+ DatumInputApiDocs.PREVIEW_DATA_NOTE + "\n"
					+ DatumInputApiDocs.ENDPOINT_CONTENT_TYPE_NOTE + "\n\n"
					+ DatumInputApiDocs.UNKNOWN_TRANSFORM_NOTE + "\nThe same is true for the endpoint.",
			externalDocs = @ExternalDocumentation(description = "Transform endpoint parameters preview",
					url = UserApiDocs.DATUM_INPUT_API_URL + "#transform-endpoint-parameters-preview"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "preview", summary = "JSON data, with a query parameter and the previous data",
							value = DatumInputApiExamples.PREVIEW_PARAMETERS_INPUT)))
	@ApiResponse(responseCode = "200", description = "The result of the preview.",
			useReturnTypeSchema = true,
			content = @Content(examples = {
					@ExampleObject(name = "preview", summary = "Converted data",
							value = DatumInputApiExamples.PREVIEW_ENDPOINT),
					@ExampleObject(name = "error", summary = "Data that is not valid",
							value = DatumInputApiExamples.PREVIEW_ERROR) }))
	// @formatter:on
	@RequestMapping(value = "/transforms/{transformId}/preview/{endpointId}/params",
			method = RequestMethod.POST, consumes = MediaType.APPLICATION_JSON_VALUE)
	public Result<TransformOutput> previewEndpointTransform(
			@Parameter(description = "The ID of the transform to preview.",
					example = "1") @PathVariable Long transformId,
			@Parameter(description = "The ID of the endpoint to use the settings of.",
					example = DatumInputApiDocs.ENDPOINT_ID_EXAMPLE) @PathVariable UUID endpointId,
			@Valid @RequestBody PreviewTransformInput previewInput) throws IOException {
		UserLongCompositePK id = new UserLongCompositePK(getCurrentActorUserId(), transformId);

		MediaType mediaType = MediaType.parseMediaType(previewInput.contentType());
		Charset encoding = (mediaType.getCharset() != null ? mediaType.getCharset()
				: StandardCharsets.UTF_8);
		InputStream input = previewData(
				new ByteArrayInputStream(previewInput.data().getBytes(encoding)));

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
		var result = userDatumInputBiz.previewTransform(id, endpointId, mediaType, input, parameters);

		return success(result);
	}

	/**
	 * List endpoints.
	 *
	 * @param filter
	 *        the search criteria
	 * @return the matching endpoints
	 */
	// @formatter:off
	@Operation(operationId = "datumInputEndpointList",
			summary = "List endpoints",
			description = """
					List the endpoints of the account that match optional search criteria, sorted by ID.""",
			externalDocs = @ExternalDocumentation(description = "Endpoint list",
					url = UserApiDocs.DATUM_INPUT_API_URL + "#endpoint-list"),
			parameters = {
					@Parameter(name = "filter", description = "The search criteria.",
							schema = @Schema(implementation = DatumInputEndpointFindParameters.class),
							style = ParameterStyle.FORM, explode = Explode.TRUE) })
	@ApiResponse(responseCode = "200", description = "The matching endpoints.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "list", summary = "One endpoint",
					value = DatumInputApiExamples.ENDPOINT_LIST)))
	// @formatter:on
	@RequestMapping(value = "/endpoints", method = RequestMethod.GET)
	public Result<FilterResults<EndpointConfiguration, UserUuidPK>> listEndpointConfigurations(
			BasicFilter filter) {
		FilterResults<EndpointConfiguration, UserUuidPK> result = userDatumInputBiz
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
	@Operation(operationId = "datumInputEndpointCreate",
			summary = "Create an endpoint",
			description = """
					Create an endpoint. Its ID is part of the URL to post data to, that the [datum input
					guide](""" + UserApiDocs.DATUM_INPUT_GUIDE_URL + """
					#posting-data) describes. To post data to it, authorize a credential for it.

					A transform that the account does not have gets a `422` response, with the code
					`DAO.00105`.

					""" + DatumInputApiDocs.ENDPOINT_POLICY_NOTE + "\n"
					+ DatumInputApiDocs.ENDPOINT_NODE_SOURCE_NOTE,
			externalDocs = @ExternalDocumentation(description = "Endpoint create",
					url = UserApiDocs.DATUM_INPUT_API_URL + "#endpoint-create"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "endpoint", summary = "An endpoint for one meter",
							value = DatumInputApiExamples.ENDPOINT_INPUT)))
	@ApiResponse(responseCode = "201", description = "The created endpoint, with its ID.",
			useReturnTypeSchema = true,
			headers = @Header(name = "Location", description = "The path of the created endpoint.",
					schema = @Schema(type = "string",
							example = "/solaruser/api/v1/sec/user/din/endpoints/"
									+ DatumInputApiDocs.ENDPOINT_ID_EXAMPLE)),
			content = @Content(examples = @ExampleObject(name = "endpoint", summary = "An endpoint",
					value = DatumInputApiExamples.ENDPOINT)))
	// @formatter:on
	@RequestMapping(value = "/endpoints", method = RequestMethod.POST)
	public ResponseEntity<Result<EndpointConfiguration>> createEndpointConfiguration(
			@Valid @RequestBody EndpointConfigurationInput input) {
		UserUuidPK id = UserUuidPK.unassignedUuidKey(getCurrentActorUserId());
		EndpointConfiguration result = userDatumInputBiz.saveConfiguration(id, input);
		URI loc = uriWithoutHost(fromMethodCall(
				on(UserDatumInputController.class).getEndpointConfiguration(result.getEndpointId())));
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
	@Operation(operationId = "datumInputEndpointView",
			summary = "View an endpoint",
			description = """
					View an endpoint.
					""" + DatumInputApiDocs.UNKNOWN_ENDPOINT_NOTE,
			externalDocs = @ExternalDocumentation(description = "Endpoint view",
					url = UserApiDocs.DATUM_INPUT_API_URL + "#endpoint-view"))
	@ApiResponse(responseCode = "200", description = "The endpoint.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "endpoint", summary = "An endpoint",
					value = DatumInputApiExamples.ENDPOINT)))
	// @formatter:on
	@RequestMapping(value = "/endpoints/{endpointId}", method = RequestMethod.GET)
	public Result<EndpointConfiguration> getEndpointConfiguration(
			@Parameter(description = "The ID of the endpoint to view.",
					example = DatumInputApiDocs.ENDPOINT_ID_EXAMPLE) @PathVariable UUID endpointId) {
		UserUuidPK id = new UserUuidPK(getCurrentActorUserId(), endpointId);
		return success(userDatumInputBiz.configurationForId(id, EndpointConfiguration.class));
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
	@Operation(operationId = "datumInputEndpointUpdate",
			summary = "Update an endpoint",
			description = """
					Replace the settings of an endpoint with the complete ones given. The ID does not change.
					""" + DatumInputApiDocs.UNKNOWN_ENDPOINT_NOTE + "\n\n"
					+ DatumInputApiDocs.ENDPOINT_POLICY_NOTE + "\n"
					+ DatumInputApiDocs.ENDPOINT_NODE_SOURCE_NOTE + "\n\n" + UserApiDocs.SAVED_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "Endpoint update",
					url = UserApiDocs.DATUM_INPUT_API_URL + "#endpoint-update"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "endpoint", summary = "An endpoint for one meter",
							value = DatumInputApiExamples.ENDPOINT_INPUT)))
	@ApiResponse(responseCode = "200", description = "The saved endpoint.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "endpoint", summary = "An endpoint",
					value = DatumInputApiExamples.ENDPOINT)))
	// @formatter:on
	@RequestMapping(value = "/endpoints/{endpointId}", method = RequestMethod.PUT)
	public Result<EndpointConfiguration> updateEndpointConfiguration(
			@Parameter(description = "The ID of the endpoint to update.",
					example = DatumInputApiDocs.ENDPOINT_ID_EXAMPLE) @PathVariable UUID endpointId,
			@Valid @RequestBody EndpointConfigurationInput input) {
		UserUuidPK id = new UserUuidPK(getCurrentActorUserId(), endpointId);
		EndpointConfiguration result = userDatumInputBiz.saveConfiguration(id, input);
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
	@Operation(operationId = "datumInputEndpointEnable",
			summary = "Enable or disable an endpoint",
			description = """
					Enable or disable an endpoint.
					""" + DatumInputApiDocs.UNKNOWN_ENDPOINT_NOTE + "\n\n"
					+ UserApiDocs.SAVED_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "Endpoint update enabled",
					url = UserApiDocs.DATUM_INPUT_API_URL + "#endpoint-update-enabled"))
	@ApiResponse(responseCode = "200", description = "The endpoint was updated.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(value = "/endpoints/{endpointId}/enabled/{enabled}", method = RequestMethod.POST)
	public Result<Void> enableEndpointConfiguration(
			@Parameter(description = "The ID of the endpoint to update.",
					example = DatumInputApiDocs.ENDPOINT_ID_EXAMPLE) @PathVariable UUID endpointId,
			@Parameter(description = "`true` to enable, or `false` to disable.",
					example = "true") @PathVariable boolean enabled) {
		UserUuidPK id = new UserUuidPK(getCurrentActorUserId(), endpointId);
		userDatumInputBiz.enableConfiguration(id, enabled, EndpointConfiguration.class);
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
	@Operation(operationId = "datumInputEndpointDelete",
			summary = "Delete an endpoint",
			description = """
					Delete an endpoint, with its authorizations. An endpoint that does not exist is ignored. The
					datum that were posted to it are kept.

					""" + UserApiDocs.SAVED_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "Endpoint delete",
					url = UserApiDocs.DATUM_INPUT_API_URL + "#endpoint-delete"))
	@ApiResponse(responseCode = "200", description = "The endpoint was deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(value = "/endpoints/{endpointId}", method = RequestMethod.DELETE)
	public Result<Void> deleteEndpointConfiguration(
			@Parameter(description = "The ID of the endpoint to delete.",
					example = DatumInputApiDocs.ENDPOINT_ID_EXAMPLE) @PathVariable UUID endpointId) {
		UserUuidPK id = new UserUuidPK(getCurrentActorUserId(), endpointId);
		userDatumInputBiz.deleteConfiguration(id, EndpointConfiguration.class);
		return success();
	}

	/**
	 * List endpoint authorizations.
	 *
	 * @param filter
	 *        the search criteria
	 * @return the matching authorizations
	 */
	// @formatter:off
	@Operation(operationId = "datumInputEndpointAuthorizationList",
			summary = "List endpoint authorizations",
			description = """
					List the authorizations of the account that match optional search criteria, sorted by endpoint
					ID and credential ID.""",
			externalDocs = @ExternalDocumentation(description = "Endpoint Authorization list",
					url = UserApiDocs.DATUM_INPUT_API_URL + "#endpoint-authorization-list"),
			parameters = {
					@Parameter(name = "filter", description = "The search criteria.",
							schema = @Schema(implementation = DatumInputEndpointAuthorizationFindParameters.class),
							style = ParameterStyle.FORM, explode = Explode.TRUE) })
	@ApiResponse(responseCode = "200", description = "The matching authorizations.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "list", summary = "One authorization",
					value = DatumInputApiExamples.ENDPOINT_AUTHORIZATION_LIST)))
	// @formatter:on
	@RequestMapping(value = "/endpoints/auths", method = RequestMethod.GET)
	public Result<FilterResults<EndpointAuthConfiguration, UserUuidLongCompositePK>> listEndpointAuthConfigurations(
			BasicFilter filter) {
		FilterResults<EndpointAuthConfiguration, UserUuidLongCompositePK> result = userDatumInputBiz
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
	@Operation(operationId = "datumInputEndpointAuthorizationSave",
			summary = "Save an endpoint authorization",
			description = """
					Authorize a credential to post data to an endpoint, or update that authorization. An endpoint
					can have any number of credentials, and a credential any number of endpoints. A post is only
					accepted if the endpoint, the credential, and the authorization are all enabled.

					An endpoint or credential that the account does not have gets a `422` response, with the code
					`DAO.00105`.

					""" + DatumInputApiDocs.ENDPOINT_AUTHORIZATION_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "Endpoint Authorization save",
					url = UserApiDocs.DATUM_INPUT_API_URL + "#endpoint-authorization-save"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "authorization", summary = "An enabled authorization",
							value = DatumInputApiExamples.ENDPOINT_AUTHORIZATION_INPUT)))
	@ApiResponse(responseCode = "201", description = "The saved authorization, whether it is new or not.",
			useReturnTypeSchema = true,
			headers = @Header(name = "Location", description = "The path of the authorization.",
					schema = @Schema(type = "string",
							example = "/solaruser/api/v1/sec/user/din/endpoints/"
									+ DatumInputApiDocs.ENDPOINT_ID_EXAMPLE + "/auths/1")),
			content = @Content(examples = @ExampleObject(name = "authorization", summary = "An authorization",
					value = DatumInputApiExamples.ENDPOINT_AUTHORIZATION)))
	// @formatter:on
	@RequestMapping(value = "/endpoints/{endpointId}/auths/{credentialId}", method = RequestMethod.PUT)
	public ResponseEntity<Result<EndpointAuthConfiguration>> createEndpointAuthConfiguration(
			@Parameter(description = "The ID of the endpoint.",
					example = DatumInputApiDocs.ENDPOINT_ID_EXAMPLE) @PathVariable UUID endpointId,
			@Parameter(description = "The ID of the credential.",
					example = "1") @PathVariable Long credentialId,
			@Valid @RequestBody EndpointAuthConfigurationInput input) {
		UserUuidLongCompositePK id = new UserUuidLongCompositePK(getCurrentActorUserId(), endpointId,
				credentialId);
		EndpointAuthConfiguration result = userDatumInputBiz.saveConfiguration(id, input);
		URI loc = uriWithoutHost(fromMethodCall(on(UserDatumInputController.class)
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
	@Operation(operationId = "datumInputEndpointAuthorizationView",
			summary = "View an endpoint authorization",
			description = """
					View the authorization of a credential for an endpoint.
					""" + DatumInputApiDocs.UNKNOWN_AUTHORIZATION_NOTE,
			externalDocs = @ExternalDocumentation(description = "Endpoint Authorization view",
					url = UserApiDocs.DATUM_INPUT_API_URL + "#endpoint-authorization-view"))
	@ApiResponse(responseCode = "200", description = "The authorization.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "authorization", summary = "An authorization",
					value = DatumInputApiExamples.ENDPOINT_AUTHORIZATION)))
	// @formatter:on
	@RequestMapping(value = "/endpoints/{endpointId}/auths/{credentialId}", method = RequestMethod.GET)
	public Result<EndpointAuthConfiguration> getEndpointAuthConfiguration(
			@Parameter(description = "The ID of the endpoint.",
					example = DatumInputApiDocs.ENDPOINT_ID_EXAMPLE) @PathVariable UUID endpointId,
			@Parameter(description = "The ID of the credential.",
					example = "1") @PathVariable Long credentialId) {
		UserUuidLongCompositePK id = new UserUuidLongCompositePK(getCurrentActorUserId(), endpointId,
				credentialId);
		return success(userDatumInputBiz.configurationForId(id, EndpointAuthConfiguration.class));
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
	@Operation(operationId = "datumInputEndpointAuthorizationEnable",
			summary = "Enable or disable an endpoint authorization",
			description = """
					Enable or disable the authorization of a credential for an endpoint.
					""" + DatumInputApiDocs.UNKNOWN_AUTHORIZATION_NOTE + "\n\n"
					+ DatumInputApiDocs.ENDPOINT_AUTHORIZATION_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "Endpoint Authorization update enabled",
					url = UserApiDocs.DATUM_INPUT_API_URL + "#endpoint-authorization-update-enabled"))
	@ApiResponse(responseCode = "200", description = "The authorization was updated.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(value = "/endpoints/{endpointId}/auths/{credentialId}/enabled/{enabled}",
			method = RequestMethod.POST)
	public Result<Void> enableEndpointAuthConfiguration(
			@Parameter(description = "The ID of the endpoint.",
					example = DatumInputApiDocs.ENDPOINT_ID_EXAMPLE) @PathVariable UUID endpointId,
			@Parameter(description = "The ID of the credential.",
					example = "1") @PathVariable Long credentialId,
			@Parameter(description = "`true` to enable, or `false` to disable.",
					example = "true") @PathVariable boolean enabled) {
		UserUuidLongCompositePK id = new UserUuidLongCompositePK(getCurrentActorUserId(), endpointId,
				credentialId);
		userDatumInputBiz.enableConfiguration(id, enabled, EndpointAuthConfiguration.class);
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
	@Operation(operationId = "datumInputEndpointAuthorizationDelete",
			summary = "Delete an endpoint authorization",
			description = """
					Delete the authorization of a credential for an endpoint. The endpoint and the credential are
					kept. An authorization that does not exist is ignored.

					""" + DatumInputApiDocs.ENDPOINT_AUTHORIZATION_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "Endpoint Authorization delete",
					url = UserApiDocs.DATUM_INPUT_API_URL + "#endpoint-authorization-delete"))
	@ApiResponse(responseCode = "200", description = "The authorization was deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(value = "/endpoints/{endpointId}/auths/{credentialId}",
			method = RequestMethod.DELETE)
	public Result<Void> deleteEndpointAuthConfiguration(
			@Parameter(description = "The ID of the endpoint.",
					example = DatumInputApiDocs.ENDPOINT_ID_EXAMPLE) @PathVariable UUID endpointId,
			@Parameter(description = "The ID of the credential.",
					example = "1") @PathVariable Long credentialId) {
		UserUuidLongCompositePK id = new UserUuidLongCompositePK(getCurrentActorUserId(), endpointId,
				credentialId);
		userDatumInputBiz.deleteConfiguration(id, EndpointAuthConfiguration.class);
		return success();
	}

}
