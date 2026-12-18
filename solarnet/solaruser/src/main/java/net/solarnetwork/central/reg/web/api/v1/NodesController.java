/* ==================================================================
 * NodesController.java - Jan 23, 2015 3:42:36 PM
 *
 * Copyright 2007-2015 SolarNetwork.net Dev Team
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
import static net.solarnetwork.domain.Result.error;
import static net.solarnetwork.domain.Result.success;
import static net.solarnetwork.util.ObjectUtils.nonnull;
import java.io.Serial;
import java.security.KeyStore;
import java.security.cert.X509Certificate;
import java.time.Instant;
import java.time.Period;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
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
import net.solarnetwork.central.RepeatableTaskException;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;
import net.solarnetwork.central.reg.web.domain.node.NodeApiExamples;
import net.solarnetwork.central.reg.web.domain.node.NodeArchivedStatusInput;
import net.solarnetwork.central.reg.web.domain.node.NodeCertificatePasswordInput;
import net.solarnetwork.central.reg.web.domain.node.NodeCreateInput;
import net.solarnetwork.central.reg.web.domain.node.NodeFindParameters;
import net.solarnetwork.central.reg.web.domain.node.UserNodeCertificateDetailsResponse;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.user.biz.RegistrationBiz;
import net.solarnetwork.central.user.biz.UserBiz;
import net.solarnetwork.central.user.dao.BasicUserNodeFilter;
import net.solarnetwork.central.user.domain.NewNodeRequest;
import net.solarnetwork.central.user.domain.UserNode;
import net.solarnetwork.central.user.domain.UserNodeCertificate;
import net.solarnetwork.central.user.domain.UserNodeCertificateInstallationStatus;
import net.solarnetwork.central.user.domain.UserNodeCertificateRenewal;
import net.solarnetwork.central.user.domain.UserNodeConfirmation;
import net.solarnetwork.central.user.domain.UserNodeInfo;
import net.solarnetwork.central.web.GlobalExceptionRestController;
import net.solarnetwork.central.web.domain.ApiDocs;
import net.solarnetwork.central.web.domain.ApiExamples;
import net.solarnetwork.central.web.domain.ResultResponse;
import net.solarnetwork.dao.BasicFilterResults;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.domain.NetworkCertificate;
import net.solarnetwork.domain.Result;
import net.solarnetwork.service.CertificateException;
import net.solarnetwork.service.CertificateService;

/**
 * Controller for user nodes web service API.
 *
 * @author matt
 * @version 2.6
 */
@GlobalExceptionRestController
@Controller("v1nodesController")
// note no @RequestMapping because of getMyNodes() same path with MyNodesController
// @formatter:off
@Tag(name = "node", description = """
		Methods to manage the nodes of an account: list and find them, archive them, create them
		with a certificate, and manage their certificates. SolarNode itself joins an account by
		accepting an invitation with the associate method.""",
		externalDocs = @ExternalDocumentation(description = "SolarUser API",
				url = UserApiDocs.USER_API_URL))
// @formatter:on
public class NodesController {

	private final Logger log = LoggerFactory.getLogger(NodesController.class);

	private final UserBiz userBiz;
	private final CertificateService certificateService;
	private final RegistrationBiz registrationBiz;

	/**
	 * Constructor.
	 *
	 * @param userBiz
	 *        The {@link UserBiz}.
	 * @param certificateService
	 *        The {@link CertificateService}.
	 * @param registrationBiz
	 *        the {@link RegistrationBiz}
	 */
	@Autowired
	public NodesController(UserBiz userBiz, CertificateService certificateService,
			RegistrationBiz registrationBiz) {
		super();
		this.userBiz = userBiz;
		this.certificateService = certificateService;
		this.registrationBiz = registrationBiz;
	}

	/**
	 * Get a listing of nodes for the active user.
	 *
	 * @return The list of nodes available to the active user.
	 */
	// @formatter:off
	@Operation(operationId = "nodeList",
			summary = "List nodes",
			description = """
					List all the nodes of the account, except archived nodes, sorted by node ID.
					Every node is returned in one page.""",
			externalDocs = @ExternalDocumentation(description = "Node list",
					url = UserApiDocs.USER_API_URL + "#node-list"))
	@ApiResponse(responseCode = "200", description = "The nodes.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "list", summary = "Nodes",
					value = NodeApiExamples.NODE_LIST)))
	// @formatter:on
	@RequestMapping(value = { "/api/v1/sec/nodes", "/api/v1/sec/nodes/" }, method = RequestMethod.GET)
	@ResponseBody
	public Result<FilterResults<UserNode, Long>> getMyNodes() {
		List<UserNode> nodes = userBiz.getUserNodes(getCurrentActorUserId());
		FilterResults<UserNode, Long> result = new BasicFilterResults<>(nodes, (long) nodes.size(), 0L,
				nodes.size());
		return success(result);
	}

	/**
	 * Get a listing of nodes for the active user matching a search criteria.
	 *
	 * @return The list of nodes available to the active user.
	 */
	// @formatter:off
	@Operation(operationId = "nodeFind",
			summary = "Find nodes",
			description = """
					Find the nodes of the account that match optional search criteria, except
					archived nodes. The page has no `totalResults`.""",
			externalDocs = @ExternalDocumentation(description = "Node find",
					url = UserApiDocs.USER_API_URL + "#node-find"),
			parameters = {
					@Parameter(name = "filter", description = "The search criteria.",
							schema = @Schema(implementation = NodeFindParameters.class),
							style = ParameterStyle.FORM, explode = Explode.TRUE) })
	@ApiResponse(responseCode = "200", description = "The matching nodes.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "list", summary = "Nodes",
					value = NodeApiExamples.NODE_FIND)))
	// @formatter:on
	@RequestMapping(value = "/api/v1/sec/nodes/find", method = RequestMethod.GET)
	@ResponseBody
	public Result<FilterResults<UserNodeInfo, Long>> findNodes(BasicUserNodeFilter filter) {
		return success(userBiz.findUserNodeInfos(getCurrentActorUserId(), filter));
	}

	/**
	 * Get a listing of pending node confirmations for the active user.
	 *
	 * @return The list of pending node confirmations for the active user.
	 */
	// @formatter:off
	@Operation(operationId = "nodePendingList",
			summary = "List pending node invitations",
			description = """
					List the account's node invitations that no node has accepted yet. Every
					invitation is returned in one page.""",
			externalDocs = @ExternalDocumentation(description = "Associate node",
					url = UserApiDocs.USER_API_URL + "#associate-node"))
	@ApiResponse(responseCode = "200", description = "The pending invitations.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "list", summary = "Invitations",
					value = NodeApiExamples.PENDING_NODE_LIST)))
	// @formatter:on
	@RequestMapping(value = { "/u/sec/my-nodes/pending", "/api/v1/sec/nodes/pending" },
			method = RequestMethod.GET)
	@ResponseBody
	public Result<FilterResults<UserNodeConfirmation, Long>> getPendingNodes() {
		List<UserNodeConfirmation> pending = userBiz
				.getPendingUserNodeConfirmations(getCurrentActorUserId());
		FilterResults<UserNodeConfirmation, Long> result = new BasicFilterResults<>(pending,
				(long) pending.size(), 0L, pending.size());
		return success(result);
	}

	/**
	 * Get a list of all archived nodes.
	 *
	 * @return All archived nodes.
	 * @since 1.1
	 */
	// @formatter:off
	@Operation(operationId = "nodeArchivedList",
			summary = "List archived nodes",
			description = """
					List the archived nodes of the account, sorted by node ID, as a list rather
					than a page.""",
			externalDocs = @ExternalDocumentation(description = "Node archived list",
					url = UserApiDocs.USER_API_URL + "#node-archived-list"))
	@ApiResponse(responseCode = "200", description = "The archived nodes.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "list", summary = "Nodes",
					value = NodeApiExamples.ARCHIVED_NODE_LIST)))
	// @formatter:on
	@RequestMapping(value = { "/u/sec/my-nodes/archived", "/api/v1/sec/nodes/archived" },
			method = RequestMethod.GET)
	@ResponseBody
	public Result<List<UserNode>> getArchivedNodes() {
		List<UserNode> nodes = userBiz.getArchivedUserNodes(getCurrentActorUserId());
		return success(nodes);
	}

	/**
	 * Update the archived status of a set of nodes.
	 *
	 * @param input
	 *        the node IDs to update the archived status of, and {@code true} to
	 *        archive or {@code false} to un-archive
	 * @return A success response.
	 * @since 1.1
	 */
	// @formatter:off
	@Operation(operationId = "nodeArchivedUpdate",
			summary = "Update the archived status of nodes",
			description = """
					Archive nodes, or stop archiving them. Archived nodes are left out of the node
					list. A node that is not the account's gets a `403` response, and no node is
					changed.""",
			externalDocs = @ExternalDocumentation(description = "Node archived update",
					url = UserApiDocs.USER_API_URL + "#node-archived-update"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
			content = @Content(mediaType = MediaType.APPLICATION_FORM_URLENCODED_VALUE,
					schema = @Schema(implementation = NodeArchivedStatusInput.class)))
	@ApiResponse(responseCode = "200", description = "The nodes were updated.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(value = { "/u/sec/my-nodes/archived", "/api/v1/sec/nodes/archived" },
			method = RequestMethod.POST)
	@ResponseBody
	public Result<Object> updateArchivedStatus(
			@Parameter(hidden = true) @Valid NodeArchivedStatusInput input) {
		userBiz.updateUserNodeArchivedStatus(getCurrentActorUserId(),
				nonnull(input.getNodeIds(), "nodeIds").toArray(Long[]::new),
				nonnull(input.getArchived(), "archived"));
		return success();
	}

	/**
	 * Manually create a new node, without going through the
	 * invitation/association process.
	 *
	 * @param input
	 *        the time zone ID, country code, and the password to use for the
	 *        certificate store
	 * @return the new node details
	 * @since 1.2
	 */
	// @formatter:off
	@Operation(operationId = "nodeCreate",
			summary = "Create a node with a certificate",
			description = """
					Create a node with a certificate, without the invitation and association
					process. This suits applications that post data to SolarNetwork as a node, and
					so need a node certificate. Download the certificate with the node certificate
					download method, using the node ID from the response.

					The node's location is found from the country and time zone, and created if
					there is none.""",
			externalDocs = @ExternalDocumentation(description = "Create node certificate",
					url = UserApiDocs.USER_API_URL + "#create-node-certificate"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
			content = @Content(mediaType = MediaType.APPLICATION_FORM_URLENCODED_VALUE,
					schema = @Schema(implementation = NodeCreateInput.class)))
	@ApiResponse(responseCode = "200", description = "The new node, with its certificate's status.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "node", summary = "Node",
					value = NodeApiExamples.NODE_CREATED)))
	// @formatter:on
	@RequestMapping(value = { "/u/sec/my-nodes/create-cert", "/api/v1/sec/nodes/create-cert" },
			method = RequestMethod.POST)
	@ResponseBody
	public Result<UserNode> manuallyCreateNode(@Parameter(hidden = true) @Valid NodeCreateInput input) {
		final String timeZoneId = nonnull(input.getTimeZone(), "timeZone");
		final String countryCode = nonnull(input.getCountry(), "country");
		final String keystorePassword = nonnull(input.getKeystorePassword(), "keystorePassword");
		String lang = "en";
		for ( Locale locale : Locale.getAvailableLocales() ) {
			if ( locale.getCountry().equals(countryCode) ) {
				lang = locale.getLanguage();
			}
		}
		final Locale locale = Locale.of(lang, countryCode);
		final TimeZone timeZone = TimeZone.getTimeZone(timeZoneId);
		NewNodeRequest req = new NewNodeRequest(getCurrentActorUserId(), keystorePassword, timeZone,
				locale);
		return success(registrationBiz.createNodeManually(req));
	}

	/**
	 * Handle an {@link CertificateException}.
	 *
	 * @param e
	 *        the exception
	 * @return an error response object
	 */
	@ExceptionHandler(CertificateException.class)
	@ResponseBody
	@ResponseStatus(code = HttpStatus.FORBIDDEN)
	public Result<Void> handleAuthorizationException(CertificateException e) {
		log.debug("CertificateException in {} controller: {}", getClass().getSimpleName(),
				e.getMessage());
		return error(null, e.getMessage());
	}

	/**
	 * Get a certificate as a PEM encoded value file attachment.
	 *
	 * @param nodeId
	 *        the ID of the node to get the certificate for
	 * @return the response data
	 * @since 1.2
	 */
	// @formatter:off
	@Operation(operationId = "nodeCertificateDownload",
			summary = "Download a node certificate",
			description = """
					Download a node's PKCS#12 certificate store, with the node's private key and
					certificate chain. It is encrypted with the password given when the node's
					certificate was created, which SolarNetwork does not keep. A node that is not
					the account's, or has no certificate, gets a `403` response. Errors are JSON
					when the `Accept` header allows only the certificate store.""",
			externalDocs = @ExternalDocumentation(description = "Node certificate download",
					url = UserApiDocs.USER_API_URL + "#node-certificate-download"),
			parameters = @Parameter(name = "nodeId", description = "The ID of the node.",
					example = "123"))
	@ApiResponse(responseCode = "200", description = "The certificate store.",
			headers = @Header(name = HttpHeaders.CONTENT_DISPOSITION,
					description = "A suggested file name for the certificate store.",
					schema = @Schema(type = "string",
							example = "attachment; filename=solarnode-123.p12")),
			content = @Content(mediaType = "application/x-pkcs12",
					schema = @Schema(type = "string", format = "binary")))
	// @formatter:on
	@RequestMapping(value = { "/u/sec/my-nodes/cert/{nodeId}", "/api/v1/sec/nodes/cert/{nodeId}" },
			method = RequestMethod.GET)
	@ResponseBody
	public ResponseEntity<byte[]> viewCert(@PathVariable Long nodeId) {
		UserNodeCertificate cert = userBiz.getUserNodeCertificate(getCurrentActorUserId(), nodeId);
		if ( cert == null ) {
			throw new AuthorizationException(AuthorizationException.Reason.ACCESS_DENIED, nodeId);
		}

		final byte[] data = cert.getKeystoreData();

		HttpHeaders headers = new HttpHeaders();
		headers.setContentLength(data.length);
		headers.setContentType(MediaType.parseMediaType("application/x-pkcs12"));
		headers.setLastModified(System.currentTimeMillis());
		headers.setCacheControl("no-cache");

		headers.set("Content-Disposition",
				"attachment; filename=solarnode-" + cert.getNode().getId() + ".p12");

		return new ResponseEntity<>(data, headers, HttpStatus.OK);
	}

	/**
	 * Get a certificate as a {@link UserNodeCertificate} object.
	 *
	 * @param nodeId
	 *        the ID of the node to get the certificate for
	 * @param input
	 *        the password to decrypt the certificate store with
	 * @return the response data
	 * @since 1.2
	 */
	// @formatter:off
	@Operation(operationId = "nodeCertificateView",
			summary = "View a node certificate",
			description = """
					View the details of a node's certificate, read from its certificate store with
					the password given when the certificate was created. The method is `POST` so the
					password is in the request body, not the URL. Unlike most methods, the response
					is the certificate details alone, not a general response object. A wrong
					password, a node that is not the account's, or a node without a certificate
					gets a `403` response.""",
			externalDocs = @ExternalDocumentation(description = "Node certificate view",
					url = UserApiDocs.USER_API_URL + "#node-certificate-view"),
			parameters = @Parameter(name = "nodeId", description = "The ID of the node.",
					example = "123"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
			content = @Content(mediaType = MediaType.APPLICATION_FORM_URLENCODED_VALUE,
					schema = @Schema(implementation = NodeCertificatePasswordInput.class)))
	@ApiResponse(responseCode = "200", description = "The certificate details.",
			content = @Content(schema = @Schema(implementation = UserNodeCertificateDetailsResponse.class),
					examples = @ExampleObject(name = "certificate", summary = "Certificate",
							value = NodeApiExamples.CERTIFICATE_DETAILS)))
	// @formatter:on
	@RequestMapping(value = { "/u/sec/my-nodes/cert/{nodeId}", "/api/v1/sec/nodes/cert/{nodeId}" },
			method = RequestMethod.POST)
	@ResponseBody
	public UserNodeCertificate viewCert(@PathVariable Long nodeId,
			@Parameter(hidden = true) @Valid NodeCertificatePasswordInput input) {
		return viewCert(nodeId, nonnull(input.getPassword(), "password"));
	}

	private UserNodeCertificate viewCert(Long nodeId, String password) {
		UserNodeCertificate cert = userBiz.getUserNodeCertificate(getCurrentActorUserId(), nodeId);
		if ( cert == null ) {
			throw new AuthorizationException(AuthorizationException.Reason.ACCESS_DENIED, nodeId);
		}

		final byte[] data = cert.getKeystoreData();

		// see if a renewal is pending
		UserNodeCertificateInstallationStatus installationStatus = null;
		if ( cert.getRequestId() != null ) {
			UserNode userNode = new UserNode(cert.getUser(), cert.getNode());
			UserNodeCertificateRenewal renewal = registrationBiz
					.getPendingNodeCertificateRenewal(userNode, cert.getRequestId());
			if ( renewal != null ) {
				installationStatus = renewal.getInstallationStatus();
			}
		}

		String pkcs7 = "";
		X509Certificate nodeCert = null;
		if ( data != null ) {
			KeyStore keystore = cert.getKeyStore(password);
			X509Certificate[] chain = cert.getNodeCertificateChain(keystore);
			if ( chain != null && chain.length > 0 ) {
				nodeCert = chain[0];
			}
			pkcs7 = certificateService.generatePKCS7CertificateChainString(chain);
		}
		return new UserNodeCertificateDecoded(cert, installationStatus, nodeCert, pkcs7,
				registrationBiz.getNodeCertificateRenewalPeriod());
	}

	/**
	 * Renew a certificate.
	 *
	 * @param nodeId
	 *        the node ID
	 * @param input
	 *        the private key password
	 * @return the renewed certificate
	 * @since 1.2
	 */
	// @formatter:off
	@Operation(operationId = "nodeCertificateRenew",
			summary = "Renew a node certificate",
			description = """
					Renew a node's certificate, then queue a [`RenewCertificate`](""" + ApiDocs.WIKI_URL + """
					SolarUser-API-enumerated-types#renewcertificate) instruction for the node to
					download and install it. A certificate can be
					renewed only after its `certificateRenewAfterDate`, a few months before it
					expires. Earlier, a wrong password, a node that is not the account's, or a node
					without a certificate gets a `403` response. If the renewal is not issued within
					a few seconds, the response is an error, and the renewal finishes later: view
					the certificate to check. Unlike most methods, the response is the certificate
					details alone, not a general response object.""",
			externalDocs = @ExternalDocumentation(description = "Node certificate renew",
					url = UserApiDocs.USER_API_URL + "#node-certificate-renew"),
			parameters = @Parameter(name = "nodeId", description = "The ID of the node.",
					example = "123"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
			content = @Content(mediaType = MediaType.APPLICATION_FORM_URLENCODED_VALUE,
					schema = @Schema(implementation = NodeCertificatePasswordInput.class)))
	@ApiResponse(responseCode = "200", description = "The renewed certificate's details.",
			content = @Content(schema = @Schema(implementation = UserNodeCertificateDetailsResponse.class),
					examples = @ExampleObject(name = "certificate", summary = "Certificate",
							value = NodeApiExamples.CERTIFICATE_DETAILS)))
	// @formatter:on
	@RequestMapping(
			value = { "/u/sec/my-nodes/cert/renew/{nodeId}", "/api/v1/sec/nodes/cert/renew/{nodeId}" },
			method = RequestMethod.POST)
	@ResponseBody
	public UserNodeCertificate renewCert(@PathVariable final Long nodeId,
			@Parameter(hidden = true) @Valid final NodeCertificatePasswordInput input) {
		final String password = nonnull(input.getPassword(), "password");
		UserNode userNode = userBiz.getUserNode(getCurrentActorUserId(), nodeId);
		if ( userNode == null ) {
			throw new AuthorizationException(AuthorizationException.Reason.ACCESS_DENIED, nodeId);
		}
		NetworkCertificate renewed = registrationBiz.renewNodeCertificate(userNode, password);
		if ( renewed != null && renewed.getNetworkCertificate() != null ) {
			return viewCert(nodeId, password);
		}
		throw new RepeatableTaskException("Certificate renewal processing");
	}

	/**
	 * Extension of {@link UserNodeCertificate} to add additional properties
	 * extracted from the certificate.
	 */
	@JsonIgnoreProperties({ "id", "node", "user" })
	@JsonPropertyOrder({ "userId", "nodeId", "created", "requestId", "certificateSubjectDN",
			"certificateIssuerDN", "certificateSerialNumber", "certificateValidFromDate",
			"certificateValidUntilDate", "certificateRenewAfterDate", "pemValue" })
	public static final class UserNodeCertificateDecoded extends UserNodeCertificate {

		@Serial
		private static final long serialVersionUID = -2314002517991208690L;

		private final UserNodeCertificateInstallationStatus installationStatus;
		private final String pemValue;
		private final X509Certificate nodeCert;
		private final Instant renewAfter;

		private UserNodeCertificateDecoded(UserNodeCertificate cert,
				UserNodeCertificateInstallationStatus installationStatus, X509Certificate nodeCert,
				String pkcs7, Period renewPeriod) {
			super();
			setCreated(cert.getCreated());
			setId(cert.getId());
			setNodeId(cert.getNodeId());
			setRequestId(cert.getRequestId());
			setUserId(cert.getUserId());
			this.installationStatus = installationStatus;
			this.pemValue = pkcs7;
			this.nodeCert = nodeCert;
			if ( nodeCert != null ) {
				if ( renewPeriod != null ) {
					this.renewAfter = nodeCert.getNotAfter().toInstant().atZone(ZoneOffset.UTC)
							.minus(renewPeriod).toInstant();
				} else {
					this.renewAfter = null;
				}
			} else {
				this.renewAfter = null;
			}
		}

		/**
		 * Get the PEM encoded certificate.
		 *
		 * @return the certificate in PEM form
		 */
		public String getPemValue() {
			return pemValue;
		}

		/**
		 * Get a hexidecimal string value of the certificate serial number.
		 *
		 * @return The certificate serial number.
		 */
		public String getCertificateSerialNumber() {
			return (nodeCert != null ? "0x" + nodeCert.getSerialNumber().toString(16) : null);
		}

		/**
		 * Get the date the certificate is valid from.
		 *
		 * @return The valid from date.
		 */
		public Instant getCertificateValidFromDate() {
			return (nodeCert != null ? nodeCert.getNotBefore().toInstant() : null);
		}

		/**
		 * Get the date the certificate is valid until.
		 *
		 * @return The valid until date.
		 */
		public Instant getCertificateValidUntilDate() {
			return (nodeCert != null ? nodeCert.getNotAfter().toInstant() : null);
		}

		/**
		 * Get the certificate subject DN.
		 *
		 * @return The certificate subject DN.
		 */
		public String getCertificateSubjectDN() {
			return (nodeCert != null ? nodeCert.getSubjectX500Principal().getName() : null);
		}

		/**
		 * Get the certificate issuer DN.
		 *
		 * @return The certificate issuer DN.
		 */
		public String getCertificateIssuerDN() {
			return (nodeCert != null ? nodeCert.getIssuerX500Principal().getName() : null);
		}

		/**
		 * Get a date after which the certificate may be renewed.
		 *
		 * @return A renewal minimum date.
		 */
		public Instant getCertificateRenewAfterDate() {
			return renewAfter;
		}

		/**
		 * Get the status of the installation process, if available.
		 *
		 * @return The installation status, or {@code null}.
		 */
		public UserNodeCertificateInstallationStatus getInstallationStatus() {
			return installationStatus;
		}

	}
}
