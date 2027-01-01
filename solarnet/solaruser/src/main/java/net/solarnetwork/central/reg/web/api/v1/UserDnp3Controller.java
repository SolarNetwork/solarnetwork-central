/* ==================================================================
 * UserDnp3Controller.java - 7/08/2023 10:24:40 am
 *
 * Copyright 2023 SolarNetwork.net Dev Team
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

import static java.lang.String.format;
import static java.util.stream.StreamSupport.stream;
import static net.solarnetwork.central.dnp3.config.SolarNetDnp3Configuration.DNP3;
import static net.solarnetwork.central.security.AuthorizationException.requireNonNullObject;
import static net.solarnetwork.central.security.CertificateUtils.X509_CERTIFICATE_FACTORY;
import static net.solarnetwork.central.web.WebUtils.throwUnlessCommitted;
import static net.solarnetwork.central.web.WebUtils.uriWithoutHost;
import static net.solarnetwork.domain.Result.success;
import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;
import static org.springframework.http.MediaType.MULTIPART_FORM_DATA_VALUE;
import static org.springframework.web.bind.annotation.RequestMethod.DELETE;
import static org.springframework.web.bind.annotation.RequestMethod.GET;
import static org.springframework.web.bind.annotation.RequestMethod.POST;
import static org.springframework.web.bind.annotation.RequestMethod.PUT;
import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.fromMethodCall;
import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.cert.Certificate;
import java.security.cert.X509Certificate;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.MimeType;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.multipart.MultipartFile;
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
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import net.solarnetwork.central.dnp3.dao.BasicFilter;
import net.solarnetwork.central.dnp3.domain.ServerAuthConfiguration;
import net.solarnetwork.central.dnp3.domain.ServerConfiguration;
import net.solarnetwork.central.dnp3.domain.ServerControlConfiguration;
import net.solarnetwork.central.dnp3.domain.ServerMeasurementConfiguration;
import net.solarnetwork.central.dnp3.domain.TrustedIssuerCertificate;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.domain.UserLongIntegerCompositePK;
import net.solarnetwork.central.domain.UserLongStringCompositePK;
import net.solarnetwork.central.domain.UserStringCompositePK;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;
import net.solarnetwork.central.reg.web.domain.dnp3.BaseDnp3FilterInput;
import net.solarnetwork.central.reg.web.domain.dnp3.Dnp3ApiDocs;
import net.solarnetwork.central.reg.web.domain.dnp3.Dnp3ApiExamples;
import net.solarnetwork.central.reg.web.domain.dnp3.Dnp3CertificatesImportInput;
import net.solarnetwork.central.reg.web.domain.dnp3.Dnp3ServerAuthorizationFilterInput;
import net.solarnetwork.central.reg.web.domain.dnp3.Dnp3ServerAuthorizationFindParameters;
import net.solarnetwork.central.reg.web.domain.dnp3.Dnp3ServerControlFilterInput;
import net.solarnetwork.central.reg.web.domain.dnp3.Dnp3ServerControlFindParameters;
import net.solarnetwork.central.reg.web.domain.dnp3.Dnp3ServerDataPointsImportInput;
import net.solarnetwork.central.reg.web.domain.dnp3.Dnp3ServerFilterInput;
import net.solarnetwork.central.reg.web.domain.dnp3.Dnp3ServerFindParameters;
import net.solarnetwork.central.reg.web.domain.dnp3.Dnp3ServerMeasurementFilterInput;
import net.solarnetwork.central.reg.web.domain.dnp3.Dnp3ServerMeasurementFindParameters;
import net.solarnetwork.central.reg.web.domain.dnp3.Dnp3TrustedIssuerCertificateFilterInput;
import net.solarnetwork.central.reg.web.domain.dnp3.Dnp3TrustedIssuerCertificateFindParameters;
import net.solarnetwork.central.reg.web.domain.dnp3.Dnp3TrustedIssuerCertificateSaveResultResponse;
import net.solarnetwork.central.security.SecurityUtils;
import net.solarnetwork.central.user.dnp3.biz.UserDnp3Biz;
import net.solarnetwork.central.user.dnp3.domain.ServerAuthConfigurationInput;
import net.solarnetwork.central.user.dnp3.domain.ServerConfigurationInput;
import net.solarnetwork.central.user.dnp3.domain.ServerConfigurations;
import net.solarnetwork.central.user.dnp3.domain.ServerControlConfigurationInput;
import net.solarnetwork.central.user.dnp3.domain.ServerMeasurementConfigurationInput;
import net.solarnetwork.central.user.dnp3.domain.TrustedIssuerCertificateInput;
import net.solarnetwork.central.web.GlobalExceptionRestController;
import net.solarnetwork.central.web.WebUtils;
import net.solarnetwork.central.web.domain.ApiExamples;
import net.solarnetwork.central.web.domain.ResultResponse;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.domain.Result;
import net.solarnetwork.service.CertificateException;

/**
 * Web service API for DNP3 management.
 *
 * @author matt
 * @version 1.3
 */
@Profile(DNP3)
@GlobalExceptionRestController
@RestController("v1Dnp3Controller")
@RequestMapping(value = { "/api/v1/sec/user/dnp3", "/u/sec/dnp3" })
// @formatter:off
@Tag(name = "dnp3", description = """
		Methods to manage Distributed Network Protocol 3 (DNP3) servers, also called outstations.
		SolarNetwork runs the servers, so that DNP3 clients can read datum streams, and operate the
		controls of nodes.

		- A **trusted issuer certificate** is of an issuer that is trusted to sign client certificates.
		- A **server** has its own clients and data points.
		- A **server authorization** lets the client with a certain certificate connect to a server.
		- A **server measurement** is a data point that clients can read: a property of a datum stream.
		- A **server control** is a data point that clients can also operate: a control of a node.

		The account needs the `ROLE_DNP3` authority for these methods, which SolarNetwork grants on
		request. Without it, they get a `403` response.""",
		externalDocs = @ExternalDocumentation(description = "DNP3 guide",
				url = UserApiDocs.DNP3_GUIDE_URL))
// @formatter:on
public class UserDnp3Controller {

	private static final MediaType CSV_RESPONSE_TYPE = new MediaType(WebUtils.TEXT_CSV_MEDIA_TYPE,
			StandardCharsets.UTF_8);

	private final UserDnp3Biz userDnp3Biz;

	/**
	 * Constructor.
	 *
	 * @param userDnp3Biz
	 *        the user DNP3 service (optional)
	 */

	public UserDnp3Controller(@Autowired(required = false) UserDnp3Biz userDnp3Biz) {
		super();
		this.userDnp3Biz = userDnp3Biz;
	}

	/**
	 * Get the {@link UserDnp3Biz}.
	 *
	 * @return the service; never {@code null}
	 * @throws UnsupportedOperationException
	 *         if the service is not available
	 */
	private UserDnp3Biz userDnp3Biz() {
		if ( userDnp3Biz == null ) {
			throw new UnsupportedOperationException("DNP3 service not available.");
		}
		return userDnp3Biz;
	}

	/**
	 * Get a filter for optional search criteria.
	 *
	 * @param criteria
	 *        the criteria
	 * @return the filter, or {@code null} without criteria
	 */
	private static @Nullable BasicFilter filter(@Nullable BaseDnp3FilterInput criteria) {
		return (criteria != null ? criteria.toFilter() : null);
	}

	/**
	 * Import a trusted issuer certificate for the current user.
	 *
	 * @param data
	 *        the input
	 * @return the parsed certificate configurations
	 */
	// @formatter:off
	@Operation(operationId = "dnp3TrustedIssuerCertificateSave",
			summary = "Import trusted issuer certificates, or enable or disable one",
			description = """
					**Import** certificates from a file, as `multipart/form-data` with a `file` part that has
					one or more PEM-encoded X.509 certificates. The response has the imported certificates as
					a list. They are all enabled. A certificate with the same subject distinguished name as
					one that the account has replaces that. A file that is not valid, or has a private key as
					well, gets a `422` response, and nothing in it is imported.

					**Enable or disable** one certificate, as `application/json` with its `subjectDn`. The
					response has that certificate alone, not a list.
					""" + Dnp3ApiDocs.UNKNOWN_CERTIFICATE_NOTE + "\n\n"
					+ Dnp3ApiDocs.CONNECTED_NOTE + " " + Dnp3ApiDocs.CERTIFICATE_CACHE_NOTE,
			externalDocs = @ExternalDocumentation(description = "Trusted Issuer Certificate import",
					url = UserApiDocs.DNP3_API_URL + "#trusted-issuer-certificate-import"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(required = true, content = {
			@Content(mediaType = MediaType.MULTIPART_FORM_DATA_VALUE,
					schema = @Schema(implementation = Dnp3CertificatesImportInput.class),
					examples = @ExampleObject(name = "import", summary = "Import a file",
							value = Dnp3ApiExamples.CERTIFICATES_IMPORT_INPUT)),
			@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					schema = @Schema(implementation = TrustedIssuerCertificateInput.class),
					examples = @ExampleObject(name = "disable", summary = "Disable a certificate",
							value = Dnp3ApiExamples.CERTIFICATE_INPUT)) })
	@ApiResponse(responseCode = "200",
			description = "The imported certificates, or the one that was enabled or disabled.",
			content = @Content(
					schema = @Schema(implementation = Dnp3TrustedIssuerCertificateSaveResultResponse.class),
					examples = {
							@ExampleObject(name = "import", summary = "Two imported certificates",
									value = Dnp3ApiExamples.CERTIFICATES_IMPORTED),
							@ExampleObject(name = "disable", summary = "A disabled certificate",
									value = Dnp3ApiExamples.CERTIFICATE) }))
	// @formatter:on
	@RequestMapping(method = POST, value = "/trusted-issuer-certs", consumes = MULTIPART_FORM_DATA_VALUE)
	public Result<Collection<TrustedIssuerCertificate>> importTrustedIssuerCertificates(
			@RequestPart("file") MultipartFile data) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		Collection<? extends Certificate> certs;
		try {
			certs = X509_CERTIFICATE_FACTORY.generateCertificates(data.getInputStream());
		} catch ( java.security.cert.CertificateException e ) {
			throw new IllegalArgumentException(
					"The file must have only PEM-encoded X.509 certificates: " + e.getMessage(), e);
		} catch ( IOException e ) {
			throw new CertificateException("Error reading certificate data.", e);
		}
		if ( certs == null || certs.isEmpty() ) {
			return success();
		}
		X509Certificate[] x509Certs = certs.stream().map(X509Certificate.class::cast)
				.toArray(X509Certificate[]::new);
		Collection<TrustedIssuerCertificate> result = userDnp3Biz().saveTrustedIssuerCertificates(userId,
				x509Certs);
		return success(result);
	}

	/**
	 * List trusted issuer certificates for the current user.
	 *
	 * @param criteria
	 *        the optional criteria; if not provided then list all certificates
	 *        for the active user
	 * @return the results
	 */
	// @formatter:off
	@Operation(operationId = "dnp3TrustedIssuerCertificateList",
			summary = "List trusted issuer certificates",
			description = """
					List the trusted issuer certificates of the account that match optional search criteria, sorted
					by subject distinguished name.""",
			externalDocs = @ExternalDocumentation(description = "Trusted Issuer Certificate list",
					url = UserApiDocs.DNP3_API_URL + "#trusted-issuer-certificate-list"),
			parameters = @Parameter(name = "criteria", description = "The search criteria.",
					schema = @Schema(implementation = Dnp3TrustedIssuerCertificateFindParameters.class),
					style = ParameterStyle.FORM, explode = Explode.TRUE))
	@ApiResponse(responseCode = "200", description = "The matching certificates.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "list", summary = "Two certificates",
					value = Dnp3ApiExamples.CERTIFICATE_LIST)))
	// @formatter:on
	@RequestMapping(method = GET, value = "/trusted-issuer-certs")
	public Result<FilterResults<TrustedIssuerCertificate, UserStringCompositePK>> listTrustedIssuerCertificates(
			final BasicFilter criteria) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		return success(userDnp3Biz().trustedIssuerCertificatesForUser(userId, criteria));
	}

	/**
	 * Delete trusted issuer certificate for the current user.
	 *
	 * @param identifier
	 *        the certificate identifier (subject DN) to delete
	 * @return the result
	 */
	@Operation(hidden = true)
	@RequestMapping(method = DELETE, value = "/trusted-issuer-certs/{identifier}")
	public Result<Void> deleteTrustedIssuerCertificate(@PathVariable String identifier) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		userDnp3Biz().deleteTrustedIssuerCertificate(userId, identifier);
		return success();
	}

	/**
	 * Delete trusted issuer certificate for the current user.
	 *
	 * @param identifier
	 *        the certificate identifier (subject DN) to delete
	 * @return the result
	 */
	// @formatter:off
	@Operation(operationId = "dnp3TrustedIssuerCertificateDelete",
			summary = "Delete a trusted issuer certificate",
			description = """
					Delete a trusted issuer certificate.
					""" + Dnp3ApiDocs.DELETE_UNKNOWN_NOTE + "\n\n"
					+ Dnp3ApiDocs.CONNECTED_NOTE + " " + Dnp3ApiDocs.CERTIFICATE_CACHE_NOTE,
			externalDocs = @ExternalDocumentation(description = "Trusted Issuer Certificate delete",
					url = UserApiDocs.DNP3_API_URL + "#trusted-issuer-certificate-delete"))
	@ApiResponse(responseCode = "200", description = "The certificate was deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(method = DELETE, value = "/trusted-issuer-certs")
	public Result<Void> deleteTrustedIssuerCertificateAlt(@Parameter(
			description = "The subject distinguished name of the certificate to delete.",
			example = Dnp3ApiDocs.SUBJECT_DN_EXAMPLE) @RequestParam("subjectDn") String identifier) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		userDnp3Biz().deleteTrustedIssuerCertificate(userId, identifier);
		return success();
	}

	/**
	 * Update the enabled status of trusted issuer certificate for the current
	 * user.
	 *
	 * @param input
	 *        the input
	 * @return the updated certificate configuration
	 */
	@Operation(hidden = true)
	@RequestMapping(method = POST, value = "/trusted-issuer-certs", consumes = APPLICATION_JSON_VALUE)
	public Result<TrustedIssuerCertificate> updateTrustedIssuerCertificateEnabledStatus(
			@Valid @RequestBody TrustedIssuerCertificateInput input) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		final String subjectDn = input.getSubjectDn();
		BasicFilter criteria = new BasicFilter();
		criteria.setSubjectDn(subjectDn);
		userDnp3Biz().updateTrustedIssuerCertificateEnabledStatus(userId, criteria, input.isEnabled());
		TrustedIssuerCertificate result = stream(
				userDnp3Biz().trustedIssuerCertificatesForUser(userId, criteria).spliterator(), false)
						.findFirst().orElse(null);
		return success(requireNonNullObject(result, subjectDn));
	}

	/**
	 * Update trusted issuer certificate enabled status for the current user.
	 *
	 * @param enabled
	 *        the enabled status to set
	 * @param criteria
	 *        the optional criteria; if not provided then update all entities
	 *        for the active user
	 * @return the result
	 */
	// @formatter:off
	@Operation(operationId = "dnp3TrustedIssuerCertificateEnable",
			summary = "Enable or disable trusted issuer certificates",
			description = """
					Enable or disable the trusted issuer certificates that match search criteria.
					""" + Dnp3ApiDocs.ENABLE_FILTER_NOTE + "\n\n"
					+ Dnp3ApiDocs.CONNECTED_NOTE + " " + Dnp3ApiDocs.CERTIFICATE_CACHE_NOTE,
			externalDocs = @ExternalDocumentation(description = "Trusted Issuer Certificate update enabled multi",
					url = UserApiDocs.DNP3_API_URL + "#trusted-issuer-certificate-update-enabled-multi"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					schema = @Schema(implementation = Dnp3TrustedIssuerCertificateFilterInput.class),
					examples = @ExampleObject(name = "filter", summary = "Some of the trusted issuer certificates",
							value = Dnp3ApiExamples.CERTIFICATE_FILTER)))
	@ApiResponse(responseCode = "200", description = "The trusted issuer certificates were updated.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(method = POST, value = "/trusted-issuer-certs/enabled/{enabled}",
			consumes = APPLICATION_JSON_VALUE)
	public Result<Void> updateTrustedIssuerCertificateEnabledStatus(
			@Parameter(description = "`true` to enable, or `false` to disable.",
					example = "false") @PathVariable boolean enabled,
			@RequestBody(
					required = false) final @Nullable Dnp3TrustedIssuerCertificateFilterInput criteria) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		userDnp3Biz().updateTrustedIssuerCertificateEnabledStatus(userId, filter(criteria), enabled);
		return success();
	}

	/**
	 * Create a new server configuration.
	 *
	 * @param input
	 *        the configuration input
	 * @return the result
	 */
	// @formatter:off
	@Operation(operationId = "dnp3ServerCreate",
			summary = "Create a server",
			description = """
					Create a server. Clients can connect once it has an authorization, and a measurement or control.""",
			externalDocs = @ExternalDocumentation(description = "Server create",
					url = UserApiDocs.DNP3_API_URL + "#server-create"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "server", summary = "A server",
							value = Dnp3ApiExamples.SERVER_INPUT)))
	@ApiResponse(responseCode = "201", description = "The created server, with its ID.", useReturnTypeSchema = true,
			headers = @Header(name = "Location", description = "The path of the created server.",
					schema = @Schema(type = "string",
							example = "/solaruser/api/v1/sec/user/dnp3/servers/1")),
			content = @Content(examples = @ExampleObject(name = "server", summary = "A server",
					value = Dnp3ApiExamples.SERVER)))
	// @formatter:on
	@RequestMapping(method = POST, value = "/servers", consumes = APPLICATION_JSON_VALUE)
	public ResponseEntity<Result<ServerConfiguration>> createServer(
			@Valid @RequestBody ServerConfigurationInput input) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		ServerConfiguration result = userDnp3Biz().createServer(userId, input);
		URI loc = uriWithoutHost(
				fromMethodCall(on(UserDnp3Controller.class).getServer(result.getServerId())));
		return ResponseEntity.created(loc).body(success(result));
	}

	/**
	 * List server configurations for the current user.
	 *
	 * @param criteria
	 *        the optional criteria; if not provided then list all servers for
	 *        the active user
	 * @return the results
	 */
	// @formatter:off
	@Operation(operationId = "dnp3ServerList",
			summary = "List servers",
			description = """
					List the servers of the account that match optional search criteria, sorted by ID.""",
			externalDocs = @ExternalDocumentation(description = "Server list",
					url = UserApiDocs.DNP3_API_URL + "#server-list"),
			parameters = @Parameter(name = "criteria", description = "The search criteria.",
					schema = @Schema(implementation = Dnp3ServerFindParameters.class),
					style = ParameterStyle.FORM, explode = Explode.TRUE))
	@ApiResponse(responseCode = "200", description = "The matching servers.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "list", summary = "One server",
					value = Dnp3ApiExamples.SERVER_LIST)))
	// @formatter:on
	@RequestMapping(method = GET, value = "/servers")
	public Result<FilterResults<ServerConfiguration, UserLongCompositePK>> listServers(
			final BasicFilter criteria) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		return success(userDnp3Biz().serversForUser(userId, criteria));
	}

	/**
	 * Update server enabled status for the current user.
	 *
	 * @param enabled
	 *        the enabled status to set
	 * @param criteria
	 *        the optional criteria; if not provided then update all entities
	 *        for the active user
	 * @return the result
	 */
	// @formatter:off
	@Operation(operationId = "dnp3ServerEnable",
			summary = "Enable or disable servers",
			description = """
					Enable or disable the servers that match search criteria.
					""" + Dnp3ApiDocs.ENABLE_FILTER_NOTE + "\n\n"
					+ Dnp3ApiDocs.CONNECTED_NOTE,
			externalDocs = @ExternalDocumentation(description = "Server update enabled",
					url = UserApiDocs.DNP3_API_URL + "#server-update-enabled"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					schema = @Schema(implementation = Dnp3ServerFilterInput.class),
					examples = @ExampleObject(name = "filter", summary = "Some of the servers",
							value = Dnp3ApiExamples.SERVER_FILTER)))
	@ApiResponse(responseCode = "200", description = "The servers were updated.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(method = POST, value = "/servers/enabled/{enabled}",
			consumes = APPLICATION_JSON_VALUE)
	public Result<Void> updateServerEnabledStatus(
			@Parameter(description = "`true` to enable, or `false` to disable.",
					example = "false") @PathVariable boolean enabled,
			@RequestBody(required = false) final @Nullable Dnp3ServerFilterInput criteria) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		userDnp3Biz().updateServerEnabledStatus(userId, filter(criteria), enabled);
		return success();
	}

	/**
	 * Get a server configuration for the current user.
	 *
	 * @param serverId
	 *        the server ID to fetch
	 * @return the configuration
	 */
	// @formatter:off
	@Operation(operationId = "dnp3ServerView",
			summary = "View a server",
			description = """
					View a server.
					""" + Dnp3ApiDocs.UNKNOWN_SERVER_NOTE,
			externalDocs = @ExternalDocumentation(description = "Server view",
					url = UserApiDocs.DNP3_API_URL + "#server-view"))
	@ApiResponse(responseCode = "200", description = "The server.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "server", summary = "A server",
					value = Dnp3ApiExamples.SERVER)))
	// @formatter:on
	@RequestMapping(method = GET, value = "/servers/{serverId}")
	public Result<ServerConfiguration> getServer(@Parameter(description = "The ID of the server.",
			example = "1") @PathVariable Long serverId) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		final BasicFilter filter = new BasicFilter();
		filter.setServerId(serverId);
		var results = userDnp3Biz().serversForUser(userId, filter);
		ServerConfiguration result = requireNonNullObject(
				stream(results.spliterator(), false).findFirst().orElse(null), serverId);
		return success(result);
	}

	/**
	 * Update a server configuration for the current user.
	 *
	 * @param serverId
	 *        the server ID to update
	 * @param input
	 *        the configuration to save
	 * @return the configuration
	 */
	// @formatter:off
	@Operation(operationId = "dnp3ServerUpdate",
			summary = "Update a server",
			description = """
					Replace the name and enabled status of a server.
					""" + Dnp3ApiDocs.UNKNOWN_SERVER_NOTE + "\n\n"
					+ Dnp3ApiDocs.CONNECTED_NOTE,
			externalDocs = @ExternalDocumentation(description = "Server update",
					url = UserApiDocs.DNP3_API_URL + "#server-update"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "server", summary = "A server",
							value = Dnp3ApiExamples.SERVER_INPUT)))
	@ApiResponse(responseCode = "200", description = "The saved server.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "server", summary = "A server",
					value = Dnp3ApiExamples.SERVER)))
	// @formatter:on
	@RequestMapping(method = PUT, value = "/servers/{serverId}", consumes = APPLICATION_JSON_VALUE)
	public Result<ServerConfiguration> updateServer(
			@Parameter(description = "The ID of the server.", example = "1") @PathVariable Long serverId,
			@Valid @RequestBody ServerConfigurationInput input) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		ServerConfiguration result = userDnp3Biz().updateServer(userId, serverId, input);
		return success(result);
	}

	/**
	 * Delete a server configuration for the current user.
	 *
	 * @param serverId
	 *        the server ID to delete
	 * @return the result
	 */
	// @formatter:off
	@Operation(operationId = "dnp3ServerDelete",
			summary = "Delete a server",
			description = """
					Delete a server, with **all of its authorizations, measurements, and controls**.
					""" + Dnp3ApiDocs.DELETE_UNKNOWN_NOTE + "\n\n"
					+ Dnp3ApiDocs.CONNECTED_NOTE,
			externalDocs = @ExternalDocumentation(description = "Server delete",
					url = UserApiDocs.DNP3_API_URL + "#server-delete"))
	@ApiResponse(responseCode = "200", description = "The server was deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(method = DELETE, value = "/servers/{serverId}")
	public Result<Void> deleteServer(@Parameter(description = "The ID of the server.",
			example = "1") @PathVariable Long serverId) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		userDnp3Biz().deleteServer(userId, serverId);
		return success();
	}

	/**
	 * List server auth configurations for the current user.
	 *
	 * @param criteria
	 *        the optional criteria; if not provided then list all servers for
	 *        the active user
	 * @return the results
	 */
	// @formatter:off
	@Operation(operationId = "dnp3ServerAuthorizationList",
			summary = "List server authorizations",
			description = """
					List the server authorizations of the account that match optional search criteria, sorted by
					server ID and identifier.""",
			externalDocs = @ExternalDocumentation(description = "Server Authorization list",
					url = UserApiDocs.DNP3_API_URL + "#server-authorization-list"),
			parameters = @Parameter(name = "criteria", description = "The search criteria.",
					schema = @Schema(implementation = Dnp3ServerAuthorizationFindParameters.class),
					style = ParameterStyle.FORM, explode = Explode.TRUE))
	@ApiResponse(responseCode = "200", description = "The matching authorizations.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "list", summary = "One authorization",
					value = Dnp3ApiExamples.AUTHORIZATION_LIST)))
	// @formatter:on
	@RequestMapping(method = GET, value = "/servers/auths")
	public Result<FilterResults<ServerAuthConfiguration, UserLongStringCompositePK>> listServerAuths(
			final BasicFilter criteria) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		return success(userDnp3Biz().serverAuthsForUser(userId, criteria));
	}

	/**
	 * Get a server auth configuration for the current user.
	 *
	 * @param serverId
	 *        the server ID to fetch
	 * @param identifier
	 *        the identifier to fetch
	 * @return the configuration
	 */
	// @formatter:off
	@Operation(operationId = "dnp3ServerAuthorizationView",
			summary = "View a server authorization",
			description = """
					View a server authorization.
					""" + Dnp3ApiDocs.UNKNOWN_AUTHORIZATION_NOTE,
			externalDocs = @ExternalDocumentation(description = "Server Authorization view",
					url = UserApiDocs.DNP3_API_URL + "#server-authorization-view"))
	@ApiResponse(responseCode = "200", description = "The authorization.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "authorization", summary = "An authorization",
					value = Dnp3ApiExamples.AUTHORIZATION)))
	// @formatter:on
	@RequestMapping(method = GET, value = "/servers/{serverId}/auths")
	public Result<ServerAuthConfiguration> getServerAuth(
			@Parameter(description = "The ID of the server.", example = "1") @PathVariable Long serverId,
			@Parameter(description = "The identifier of the authorization.",
					example = Dnp3ApiDocs.IDENTIFIER_EXAMPLE) @RequestParam("identifier") String identifier) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		final BasicFilter filter = new BasicFilter();
		filter.setServerId(serverId);
		filter.setIdentifier(identifier);
		var results = userDnp3Biz().serverAuthsForUser(userId, filter);
		ServerAuthConfiguration result = requireNonNullObject(
				stream(results.spliterator(), false).findFirst().orElse(null), identifier);
		return success(result);
	}

	/**
	 * Update a server auth configuration for the current user.
	 *
	 * @param serverId
	 *        the server ID to fetch
	 * @param input
	 *        the input
	 * @return the configuration
	 */
	// @formatter:off
	@Operation(operationId = "dnp3ServerAuthorizationSave",
			summary = "Save a server authorization",
			description = """
					Create an authorization of a server, or replace the one with the same `identifier`. The client
					can connect as long as the issuer of its certificate is trusted, and enabled.

					An identifier can only be used once **in all of SolarNetwork**. One that another server has,
					also of another account, gets a `422` response with the code `DAO.00101`.

					""" + Dnp3ApiDocs.UNKNOWN_SERVER_NOTE,
			externalDocs = @ExternalDocumentation(description = "Server Authorization Save",
					url = UserApiDocs.DNP3_API_URL + "#server-authorization-save"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "authorization", summary = "An authorization",
							value = Dnp3ApiExamples.AUTHORIZATION_INPUT)))
	@ApiResponse(responseCode = "200", description = "The saved authorization.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "authorization", summary = "An authorization",
					value = Dnp3ApiExamples.AUTHORIZATION)))
	// @formatter:on
	@RequestMapping(method = POST, value = "/servers/{serverId}/auths",
			consumes = APPLICATION_JSON_VALUE)
	public Result<ServerAuthConfiguration> saveServerAuth(
			@Parameter(description = "The ID of the server.", example = "1") @PathVariable Long serverId,
			@Valid @RequestBody ServerAuthConfigurationInput input) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		ServerAuthConfiguration result = userDnp3Biz().saveServerAuth(userId, serverId,
				input.getIdentifier(), input);
		return success(result);
	}

	/**
	 * Delete a server auth configuration for the current user.
	 *
	 * @param serverId
	 *        the server ID to fetch
	 * @param identifier
	 *        the identifier to fetch
	 * @return the result
	 */
	// @formatter:off
	@Operation(operationId = "dnp3ServerAuthorizationDelete",
			summary = "Delete a server authorization",
			description = """
					Delete a server authorization.
					""" + Dnp3ApiDocs.DELETE_UNKNOWN_NOTE + "\n\n"
					+ Dnp3ApiDocs.CONNECTED_NOTE,
			externalDocs = @ExternalDocumentation(description = "Server Authorization delete",
					url = UserApiDocs.DNP3_API_URL + "#server-authorization-delete"))
	@ApiResponse(responseCode = "200", description = "The authorization was deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(method = DELETE, value = "/servers/{serverId}/auths")
	public Result<Void> deleteServerAuth(
			@Parameter(description = "The ID of the server.", example = "1") @PathVariable Long serverId,
			@Parameter(description = "The identifier of the authorization.",
					example = Dnp3ApiDocs.IDENTIFIER_EXAMPLE) @RequestParam("identifier") String identifier) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		userDnp3Biz().deleteServerAuth(userId, serverId, identifier);
		return success();
	}

	/**
	 * Update server auth enabled status for the current user.
	 *
	 * @param enabled
	 *        the enabled status to set
	 * @param criteria
	 *        the optional criteria; if not provided then update all entities
	 *        for the active user
	 * @return the result
	 */
	// @formatter:off
	@Operation(operationId = "dnp3ServerAuthorizationEnable",
			summary = "Enable or disable server authorizations",
			description = """
					Enable or disable the server authorizations that match search criteria.
					""" + Dnp3ApiDocs.ENABLE_FILTER_NOTE + "\n\n"
					+ Dnp3ApiDocs.CONNECTED_NOTE,
			externalDocs = @ExternalDocumentation(description = "Server Authorization update enabled",
					url = UserApiDocs.DNP3_API_URL + "#server-authorization-update-enabled"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					schema = @Schema(implementation = Dnp3ServerAuthorizationFilterInput.class),
					examples = @ExampleObject(name = "filter", summary = "Some of the server authorizations",
							value = Dnp3ApiExamples.AUTHORIZATION_FILTER)))
	@ApiResponse(responseCode = "200", description = "The server authorizations were updated.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(method = POST, value = "/servers/auths/enabled/{enabled}",
			consumes = APPLICATION_JSON_VALUE)
	public Result<Void> updateServerAuthEnabledStatus(
			@Parameter(description = "`true` to enable, or `false` to disable.",
					example = "false") @PathVariable boolean enabled,
			@RequestBody(required = false) final @Nullable Dnp3ServerAuthorizationFilterInput criteria) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		userDnp3Biz().updateServerAuthEnabledStatus(userId, filter(criteria), enabled);
		return success();
	}

	/**
	 * List server measurement configurations for the current user.
	 *
	 * @param criteria
	 *        the optional criteria; if not provided then list all servers for
	 *        the active user
	 * @return the results
	 */
	// @formatter:off
	@Operation(operationId = "dnp3ServerMeasurementList",
			summary = "List server measurements",
			description = """
					List the server measurements of the account that match optional search criteria, sorted by server ID
					and index.""",
			externalDocs = @ExternalDocumentation(description = "Server Measurement list",
					url = UserApiDocs.DNP3_API_URL + "#server-measurement-list"),
			parameters = @Parameter(name = "criteria", description = "The search criteria.",
					schema = @Schema(implementation = Dnp3ServerMeasurementFindParameters.class),
					style = ParameterStyle.FORM, explode = Explode.TRUE))
	@ApiResponse(responseCode = "200", description = "The matching measurements.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "list", summary = "One measurement",
					value = Dnp3ApiExamples.MEASUREMENT_LIST)))
	// @formatter:on
	@RequestMapping(method = GET, value = "/servers/measurements")
	public Result<FilterResults<ServerMeasurementConfiguration, UserLongIntegerCompositePK>> listServerMeasurements(
			final BasicFilter criteria) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		return success(userDnp3Biz().serverMeasurementsForUser(userId, criteria));
	}

	/**
	 * Get a server measurement configuration for the current user.
	 *
	 * @param serverId
	 *        the server ID to fetch
	 * @param index
	 *        the index to fetch
	 * @return the configuration
	 */
	// @formatter:off
	@Operation(operationId = "dnp3ServerMeasurementView",
			summary = "View a server measurement",
			description = """
					View a measurement of a server.
					""" + Dnp3ApiDocs.UNKNOWN_MEASUREMENT_NOTE,
			externalDocs = @ExternalDocumentation(description = "Server Measurement view",
					url = UserApiDocs.DNP3_API_URL + "#server-measurement-view"))
	@ApiResponse(responseCode = "200", description = "The measurement.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "measurement", summary = "A measurement",
					value = Dnp3ApiExamples.MEASUREMENT)))
	// @formatter:on
	@RequestMapping(method = GET, value = "/servers/{serverId}/measurements/{index}")
	public Result<ServerMeasurementConfiguration> getServerMeasurement(
			@Parameter(description = "The ID of the server.", example = "1") @PathVariable Long serverId,
			@Parameter(description = "The index of the data point.",
					example = "0") @PathVariable Integer index) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		final BasicFilter filter = new BasicFilter();
		filter.setServerId(serverId);
		filter.setIndex(index);
		var results = userDnp3Biz().serverMeasurementsForUser(userId, filter);
		ServerMeasurementConfiguration result = requireNonNullObject(
				stream(results.spliterator(), false).findFirst().orElse(null), index);
		return success(result);
	}

	/**
	 * Update a server measurement configuration for the current user.
	 *
	 * @param serverId
	 *        the server ID to fetch
	 * @param index
	 *        the index to fetch
	 * @param input
	 *        the input
	 * @return the configuration
	 */
	// @formatter:off
	@Operation(operationId = "dnp3ServerMeasurementSave",
			summary = "Save a server measurement",
			description = """
					Create a measurement of a server, or replace the one with the same index.

					""" + Dnp3ApiDocs.DATA_POINT_NUMBERS_NOTE + "\n\n"
					+ Dnp3ApiDocs.FROZEN_COUNTERS_NOTE + "\n\n"
					+ Dnp3ApiDocs.UNKNOWN_SERVER_NOTE + "\n\n"
					+ Dnp3ApiDocs.CONNECTED_NOTE,
			externalDocs = @ExternalDocumentation(description = "Server Measurement Save",
					url = UserApiDocs.DNP3_API_URL + "#server-measurement-save"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "measurement", summary = "A measurement",
							value = Dnp3ApiExamples.MEASUREMENT_INPUT)))
	@ApiResponse(responseCode = "200", description = "The saved measurement.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "measurement", summary = "A measurement",
					value = Dnp3ApiExamples.MEASUREMENT)))
	// @formatter:on
	@RequestMapping(method = PUT, value = "/servers/{serverId}/measurements/{index}",
			consumes = APPLICATION_JSON_VALUE)
	public Result<ServerMeasurementConfiguration> saveServerMeasurement(
			@Parameter(description = "The ID of the server.", example = "1") @PathVariable Long serverId,
			@Parameter(description = "The index of the data point.",
					example = "0") @PathVariable Integer index,
			@Valid @RequestBody ServerMeasurementConfigurationInput input) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		ServerMeasurementConfiguration result = userDnp3Biz().saveServerMeasurement(userId, serverId,
				index, input);
		return success(result);
	}

	/**
	 * Delete a server measurement configuration for the current user.
	 *
	 * @param serverId
	 *        the server ID to fetch
	 * @param index
	 *        the index to fetch
	 * @return the result
	 */
	// @formatter:off
	@Operation(operationId = "dnp3ServerMeasurementDelete",
			summary = "Delete a server measurement",
			description = """
					Delete a measurement of a server. Those after it get another number in DNP3, as that has no gaps.
					""" + Dnp3ApiDocs.DELETE_UNKNOWN_NOTE + "\n\n"
					+ Dnp3ApiDocs.CONNECTED_NOTE,
			externalDocs = @ExternalDocumentation(description = "Server Measurement delete",
					url = UserApiDocs.DNP3_API_URL + "#server-measurement-delete"))
	@ApiResponse(responseCode = "200", description = "The measurement was deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(method = DELETE, value = "/servers/{serverId}/measurements/{index}")
	public Result<Void> deleteServerMeasurement(
			@Parameter(description = "The ID of the server.", example = "1") @PathVariable Long serverId,
			@Parameter(description = "The index of the data point.",
					example = "0") @PathVariable Integer index) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		userDnp3Biz().deleteServerMeasurement(userId, serverId, index);
		return success();
	}

	/**
	 * Update server measurement enabled status for the current user.
	 *
	 * @param enabled
	 *        the enabled status to set
	 * @param criteria
	 *        the optional criteria; if not provided then update all entities
	 *        for the active user
	 * @return the result
	 */
	// @formatter:off
	@Operation(operationId = "dnp3ServerMeasurementEnable",
			summary = "Enable or disable server measurements",
			description = """
					Enable or disable the server measurements that match search criteria.
					""" + Dnp3ApiDocs.ENABLE_FILTER_NOTE + "\n\n"
					+ "Data points after those that are disabled get another number in DNP3, as that has no gaps. "
					+ Dnp3ApiDocs.CONNECTED_NOTE,
			externalDocs = @ExternalDocumentation(description = "Server Measurement update enabled",
					url = UserApiDocs.DNP3_API_URL + "#server-measurement-update-enabled"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					schema = @Schema(implementation = Dnp3ServerMeasurementFilterInput.class),
					examples = @ExampleObject(name = "filter", summary = "Some of the server measurements",
							value = Dnp3ApiExamples.MEASUREMENT_FILTER)))
	@ApiResponse(responseCode = "200", description = "The server measurements were updated.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(method = POST, value = "/servers/measurements/enabled/{enabled}",
			consumes = APPLICATION_JSON_VALUE)
	public Result<Void> updateServerMeasurementEnabledStatus(
			@Parameter(description = "`true` to enable, or `false` to disable.",
					example = "false") @PathVariable boolean enabled,
			@RequestBody(required = false) final @Nullable Dnp3ServerMeasurementFilterInput criteria) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		userDnp3Biz().updateServerMeasurementEnabledStatus(userId, filter(criteria), enabled);
		return success();
	}

	/**
	 * List server control configurations for the current user.
	 *
	 * @param criteria
	 *        the optional criteria; if not provided then list all servers for
	 *        the active user
	 * @return the results
	 */
	// @formatter:off
	@Operation(operationId = "dnp3ServerControlList",
			summary = "List server controls",
			description = """
					List the server controls of the account that match optional search criteria, sorted by server ID
					and index.""",
			externalDocs = @ExternalDocumentation(description = "Server Control list",
					url = UserApiDocs.DNP3_API_URL + "#server-control-list"),
			parameters = @Parameter(name = "criteria", description = "The search criteria.",
					schema = @Schema(implementation = Dnp3ServerControlFindParameters.class),
					style = ParameterStyle.FORM, explode = Explode.TRUE))
	@ApiResponse(responseCode = "200", description = "The matching controls.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "list", summary = "One control",
					value = Dnp3ApiExamples.CONTROL_LIST)))
	// @formatter:on
	@RequestMapping(method = GET, value = "/servers/controls")
	public Result<FilterResults<ServerControlConfiguration, UserLongIntegerCompositePK>> listServerControls(
			final BasicFilter criteria) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		return success(userDnp3Biz().serverControlsForUser(userId, criteria));
	}

	/**
	 * Get a server control configuration for the current user.
	 *
	 * @param serverId
	 *        the server ID to fetch
	 * @param index
	 *        the index to fetch
	 * @return the configuration
	 */
	// @formatter:off
	@Operation(operationId = "dnp3ServerControlView",
			summary = "View a server control",
			description = """
					View a control of a server.
					""" + Dnp3ApiDocs.UNKNOWN_CONTROL_NOTE,
			externalDocs = @ExternalDocumentation(description = "Server Control view",
					url = UserApiDocs.DNP3_API_URL + "#server-control-view"))
	@ApiResponse(responseCode = "200", description = "The control.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "control", summary = "A control",
					value = Dnp3ApiExamples.CONTROL)))
	// @formatter:on
	@RequestMapping(method = GET, value = "/servers/{serverId}/controls/{index}")
	public Result<ServerControlConfiguration> getServerControl(
			@Parameter(description = "The ID of the server.", example = "1") @PathVariable Long serverId,
			@Parameter(description = "The index of the data point.",
					example = "0") @PathVariable Integer index) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		final BasicFilter filter = new BasicFilter();
		filter.setServerId(serverId);
		filter.setIndex(index);
		var results = userDnp3Biz().serverControlsForUser(userId, filter);
		ServerControlConfiguration result = requireNonNullObject(
				stream(results.spliterator(), false).findFirst().orElse(null), index);
		return success(result);
	}

	/**
	 * Update a server control configuration for the current user.
	 *
	 * @param serverId
	 *        the server ID to fetch
	 * @param index
	 *        the index to fetch
	 * @param input
	 *        the input
	 * @return the configuration
	 */
	// @formatter:off
	@Operation(operationId = "dnp3ServerControlSave",
			summary = "Save a server control",
			description = """
					Create a control of a server, or replace the one with the same index.

					""" + Dnp3ApiDocs.DATA_POINT_NUMBERS_NOTE + " " + Dnp3ApiDocs.CONTROL_NUMBERS_NOTE + "\n\n"
					+ Dnp3ApiDocs.CONTROL_OPERATION_NOTE + "\n\n"
					+ Dnp3ApiDocs.UNKNOWN_SERVER_NOTE + "\n\n"
					+ Dnp3ApiDocs.CONNECTED_NOTE,
			externalDocs = @ExternalDocumentation(description = "Server Control Save",
					url = UserApiDocs.DNP3_API_URL + "#server-control-save"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "control", summary = "A control",
							value = Dnp3ApiExamples.CONTROL_INPUT)))
	@ApiResponse(responseCode = "200", description = "The saved control.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "control", summary = "A control",
					value = Dnp3ApiExamples.CONTROL)))
	// @formatter:on
	@RequestMapping(method = PUT, value = "/servers/{serverId}/controls/{index}",
			consumes = APPLICATION_JSON_VALUE)
	public Result<ServerControlConfiguration> saveServerControl(
			@Parameter(description = "The ID of the server.", example = "1") @PathVariable Long serverId,
			@Parameter(description = "The index of the data point.",
					example = "0") @PathVariable Integer index,
			@Valid @RequestBody ServerControlConfigurationInput input) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		ServerControlConfiguration result = userDnp3Biz().saveServerControl(userId, serverId, index,
				input);
		return success(result);
	}

	/**
	 * Delete a server control configuration for the current user.
	 *
	 * @param serverId
	 *        the server ID to fetch
	 * @param index
	 *        the index to fetch
	 * @return the result
	 */
	// @formatter:off
	@Operation(operationId = "dnp3ServerControlDelete",
			summary = "Delete a server control",
			description = """
					Delete a control of a server. Those after it get another number in DNP3, as that has no gaps.
					""" + Dnp3ApiDocs.DELETE_UNKNOWN_NOTE + "\n\n"
					+ Dnp3ApiDocs.CONNECTED_NOTE,
			externalDocs = @ExternalDocumentation(description = "Server Control delete",
					url = UserApiDocs.DNP3_API_URL + "#server-control-delete"))
	@ApiResponse(responseCode = "200", description = "The control was deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(method = DELETE, value = "/servers/{serverId}/controls/{index}")
	public Result<Void> deleteServerControl(
			@Parameter(description = "The ID of the server.", example = "1") @PathVariable Long serverId,
			@Parameter(description = "The index of the data point.",
					example = "0") @PathVariable Integer index) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		userDnp3Biz().deleteServerControl(userId, serverId, index);
		return success();
	}

	/**
	 * Update server control enabled status for the current user.
	 *
	 * @param enabled
	 *        the enabled status to set
	 * @param criteria
	 *        the optional criteria; if not provided then update all entities
	 *        for the active user
	 * @return the result
	 */
	// @formatter:off
	@Operation(operationId = "dnp3ServerControlEnable",
			summary = "Enable or disable server controls",
			description = """
					Enable or disable the server controls that match search criteria.
					""" + Dnp3ApiDocs.ENABLE_FILTER_NOTE + "\n\n"
					+ "Data points after those that are disabled get another number in DNP3, as that has no gaps. "
					+ Dnp3ApiDocs.CONNECTED_NOTE,
			externalDocs = @ExternalDocumentation(description = "Server Control update enabled",
					url = UserApiDocs.DNP3_API_URL + "#server-control-update-enabled"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					schema = @Schema(implementation = Dnp3ServerControlFilterInput.class),
					examples = @ExampleObject(name = "filter", summary = "Some of the server controls",
							value = Dnp3ApiExamples.CONTROL_FILTER)))
	@ApiResponse(responseCode = "200", description = "The server controls were updated.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(method = POST, value = "/servers/controls/enabled/{enabled}",
			consumes = APPLICATION_JSON_VALUE)
	public Result<Void> updateServerControlEnabledStatus(
			@Parameter(description = "`true` to enable, or `false` to disable.",
					example = "false") @PathVariable boolean enabled,
			@RequestBody(required = false) final @Nullable Dnp3ServerControlFilterInput criteria) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		userDnp3Biz().updateServerControlEnabledStatus(userId, filter(criteria), enabled);
		return success();
	}

	/**
	 * Download an example resource to use with the
	 * {@link #importServerConfigurationCsv(Long, MultipartFile, Locale)} API.
	 *
	 * @param accept
	 *        the desired type: can be CSV or XLSX; CSV if {@code null}
	 * @return the result
	 */
	// @formatter:off
	@Operation(operationId = "dnp3ServerDataPointsCsvExample",
			summary = "Download an example of server data points",
			description = """
					Download an example of a file with the data points of a server, as CSV or as an XLSX
					spreadsheet. Save the spreadsheet as CSV to import it.

					""" + Dnp3ApiDocs.CSV_COLUMNS_NOTE,
			externalDocs = @ExternalDocumentation(description = "Server Data Points CSV view example",
					url = UserApiDocs.DNP3_API_URL + "#server-data-points-csv-view-example"))
	@ApiResponse(responseCode = "200", description = "The example file.",
			headers = @Header(name = HttpHeaders.CONTENT_DISPOSITION,
					description = "A suggested file name.",
					schema = @Schema(type = "string",
							example = "attachment; filename=\"SolarDNP3 Configuration Example.csv\"")),
			content = {
					@Content(mediaType = WebUtils.TEXT_CSV_MEDIA_TYPE_VALUE,
							schema = @Schema(type = "string", format = "binary"),
							examples = @ExampleObject(name = "csv", summary = "Data points",
									value = Dnp3ApiExamples.DATA_POINTS_CSV)),
					@Content(mediaType = WebUtils.XLSX_MEDIA_TYPE_VALUE,
							schema = @Schema(type = "string", format = "binary")) })
	// @formatter:on
	@RequestMapping(value = "/servers/csv-example", method = RequestMethod.GET,
			produces = { WebUtils.TEXT_CSV_MEDIA_TYPE_VALUE, WebUtils.XLSX_MEDIA_TYPE_VALUE })
	public ResponseEntity<Resource> getServerConfigurationCsvExample(
			@Parameter(hidden = true) @RequestHeader(value = HttpHeaders.ACCEPT,
					required = false) final @Nullable String accept) {
		final List<MediaType> acceptTypes = (accept != null ? MediaType.parseMediaTypes(accept)
				: List.of(WebUtils.TEXT_CSV_MEDIA_TYPE));
		MimeType mime = null;
		for ( MediaType acceptType : acceptTypes ) {
			if ( WebUtils.TEXT_CSV_MEDIA_TYPE.isCompatibleWith(acceptType) ) {
				mime = MimeType.valueOf(WebUtils.TEXT_CSV_MEDIA_TYPE_VALUE);
				break;
			} else if ( WebUtils.XLSX_MEDIA_TYPE.isCompatibleWith(acceptType) ) {
				mime = MimeType.valueOf(WebUtils.XLSX_MEDIA_TYPE_VALUE);
				break;
			}
		}
		if ( mime == null ) {
			return new ResponseEntity<>(HttpStatus.NOT_ACCEPTABLE);
		}
		Resource result = userDnp3Biz().serverConfigurationCsvExample(mime);
		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.asMediaType(mime));
		headers.set(HttpHeaders.CONTENT_DISPOSITION,
				format("attachment; filename=\"%s\"", result.getFilename()));
		return new ResponseEntity<>(result, headers, HttpStatus.OK);
	}

	/**
	 * Import measurement and control configuration for a specific server from a
	 * CSV resource.
	 *
	 * <p>
	 * The actor must have an associated user ID as provided by
	 * {@link SecurityUtils#getCurrentActorUserId()}.
	 * </p>
	 *
	 * @param serverId
	 *        the ID of the server configuration to import for
	 * @param data
	 *        the CSV data to import
	 * @param locale
	 *        the locale
	 * @return the result
	 * @throws IOException
	 *         if an IO error occurs
	 */
	// @formatter:off
	@Operation(operationId = "dnp3ServerDataPointsCsvImport",
			summary = "Import server data points",
			description = """
					Replace **all measurements and controls of a server** with those of a CSV file, as
					`multipart/form-data` with a `file` part. Each gets an `index` in the order of the rows,
					from `0` for the first measurement, and from `0` for the first control. What the file does
					not have is deleted, so a file with only a header row deletes them all.

					A value that is not valid gets a `422` response that says where it is, and nothing is changed.
					So does a row with less than four columns, such as those of a file that uses `;` instead
					of commas. Empty rows, and those that start with `#`, are ignored.

					""" + Dnp3ApiDocs.CSV_COLUMNS_NOTE + "\n\n"
					+ Dnp3ApiDocs.UNKNOWN_SERVER_NOTE + "\n\n"
					+ Dnp3ApiDocs.CONNECTED_NOTE,
			externalDocs = @ExternalDocumentation(description = "Server Data Points CSV import",
					url = UserApiDocs.DNP3_API_URL + "#server-data-points-csv-import"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
			content = @Content(mediaType = MediaType.MULTIPART_FORM_DATA_VALUE,
					schema = @Schema(implementation = Dnp3ServerDataPointsImportInput.class),
					examples = @ExampleObject(name = "import", summary = "Import a file",
							value = Dnp3ApiExamples.DATA_POINTS_IMPORT_INPUT)))
	@ApiResponse(responseCode = "200", description = "All data points of the server.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "points",
					summary = "A measurement and a control", value = Dnp3ApiExamples.DATA_POINTS)))
	// @formatter:on
	@RequestMapping(value = "/servers/{serverId}/csv", method = RequestMethod.POST,
			consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public Result<ServerConfigurations> importServerConfigurationCsv(
			@Parameter(description = "The ID of the server.", example = "1") @PathVariable Long serverId,
			@RequestPart("file") MultipartFile data, Locale locale) throws IOException {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		final ServerConfigurations result = userDnp3Biz().importServerConfigurationsCsv(userId, serverId,
				data, locale);
		return success(result);
	}

	/**
	 * Export measurement and control configuration for a specific server as a
	 * CSV resource.
	 *
	 * <p>
	 * The actor must have an associated user ID as provided by
	 * {@link SecurityUtils#getCurrentActorUserId()}.
	 * </p>
	 *
	 * @param serverId
	 *        the ID of the server configuration to import for
	 * @param request
	 *        the HTTP request
	 * @param response
	 *        the HTTP response
	 * @param locale
	 *        the locale
	 * @throws IOException
	 *         if an IO error occurs
	 */
	// @formatter:off
	@Operation(operationId = "dnp3ServerDataPointsCsvExport",
			summary = "Export server data points",
			description = """
					Download the measurements and controls of a server as CSV, in the form that can be
					imported. Without any it has the header row only. An import of the file gives the data
					points a new `index`, without gaps.

					""" + Dnp3ApiDocs.CSV_COLUMNS_NOTE + "\n\n"
					+ Dnp3ApiDocs.UNKNOWN_SERVER_NOTE,
			externalDocs = @ExternalDocumentation(description = "Server Data Points CSV export",
					url = UserApiDocs.DNP3_API_URL + "#server-data-points-csv-export"))
	@ApiResponse(responseCode = "200", description = "The data points.",
			headers = @Header(name = HttpHeaders.CONTENT_DISPOSITION,
					description = "A suggested file name.",
					schema = @Schema(type = "string",
							example = "attachment; filename=\"solarnet-dnp3-server-1.csv\"")),
			content = @Content(mediaType = WebUtils.TEXT_CSV_MEDIA_TYPE_VALUE,
					schema = @Schema(type = "string", format = "binary"),
					examples = @ExampleObject(name = "csv", summary = "A measurement and a control",
							value = Dnp3ApiExamples.DATA_POINTS_CSV)))
	// @formatter:on
	@RequestMapping(value = "/servers/{serverId}/csv", method = RequestMethod.GET)
	public void exportServerConfigurationCsv(
	// @formatter:off
			@Parameter(description = "The ID of the server.", example = "1") @PathVariable Long serverId,
			WebRequest request,
			HttpServletResponse response,
			Locale locale
			// @formatter:on
	) throws IOException {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		response.setContentType(CSV_RESPONSE_TYPE.toString());
		response.setHeader(HttpHeaders.CONTENT_DISPOSITION,
				"attachment; filename=\"solarnet-dnp3-server-%d.csv\"".formatted(serverId));
		final BasicFilter filter = new BasicFilter();
		filter.setServerId(serverId);
		try {
			userDnp3Biz().exportServerConfigurationsCsv(userId, filter, response.getOutputStream(),
					locale);
		} catch ( RuntimeException e ) {
			if ( !response.isCommitted() ) {
				// the response will be an error object, not a file
				response.setContentType(null);
				response.setHeader(HttpHeaders.CONTENT_DISPOSITION, null);
			}
			throwUnlessCommitted(e, request, response);
		}
	}

}
