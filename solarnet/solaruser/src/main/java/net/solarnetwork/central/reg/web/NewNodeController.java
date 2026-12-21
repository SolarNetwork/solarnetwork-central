/* ==================================================================
 * NewNodeController.java - 15/10/2016 7:14:56 AM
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

package net.solarnetwork.central.reg.web;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import io.swagger.v3.oas.annotations.ExternalDocumentation;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;
import net.solarnetwork.central.reg.web.domain.node.NodeApiExamples;
import net.solarnetwork.central.reg.web.domain.node.NodeAssociationParameters;
import net.solarnetwork.central.reg.web.domain.node.NodeAssociationResultResponse;
import net.solarnetwork.central.user.biz.RegistrationBiz;
import net.solarnetwork.central.web.domain.ApiDocs;
import net.solarnetwork.domain.NetworkAssociationDetails;
import net.solarnetwork.domain.NetworkCertificate;
import net.solarnetwork.web.jakarta.support.WebUtils;

/**
 * Web controller for confirming node association.
 *
 * @version 1.2
 */
@Controller
public class NewNodeController extends ControllerSupport {

	/** The model key for the primary result object. */
	public static final String MODEL_KEY_RESULT = "result";

	/** The default view name. */
	public static final String DEFAULT_VIEW_NAME = "xml";

	private final RegistrationBiz registrationBiz;

	/**
	 * Constructor.
	 *
	 * @param regBiz
	 *        the RegistrationBiz to use
	 */
	@Autowired
	public NewNodeController(RegistrationBiz regBiz) {
		super();
		this.registrationBiz = regBiz;
	}

	@InitBinder
	public void initBinder(WebDataBinder binder) {
		binder.setIgnoreInvalidFields(true);
	}

	/**
	 * Confirm a node association
	 *
	 * @param request
	 *        the servlet request
	 * @param username
	 *        the username
	 * @param key
	 *        the confirmation key
	 * @param model
	 *        the model
	 * @return view name
	 */
	// an older form, with no keystore password: documented by the other handler, which takes
	// the same parameters with confirmationKey
	@Operation(hidden = true)
	@RequestMapping(method = RequestMethod.POST, value = "/associate.*", params = { "username", "key" })
	public String confirmNodeAssociation(HttpServletRequest request,
			@RequestParam("username") String username, @RequestParam("key") String key, Model model) {
		NetworkAssociationDetails details = new NetworkAssociationDetails(username, key, null);
		return confirmNodeAssociation(request, details, model);
	}

	/**
	 * Confirm a node association
	 *
	 * @param request
	 *        the servlet request
	 * @param details
	 *        the association details
	 * @param model
	 *        the model
	 * @return view name
	 */
	// @formatter:off
	@Operation(operationId = "nodeAssociate",
			tags = "node",
			summary = "Associate a node",
			description = """
					Accept a node invitation, to add a new node to the account. SolarNode calls this
					method in its setup, after the SolarIn [`/identity`](""" + ApiDocs.WIKI_URL + """
					SolarIn-API#identity) method, with the details of an invitation made in
					SolarNetwork. It needs no
					security token: the invitation's confirmation key is the credential.

					The `format` path parameter chooses the response format, not the `Accept`
					header. An invitation that is not found, has expired, or has already been
					accepted gets a `403` response with no body.""",
			externalDocs = @ExternalDocumentation(description = "Associate node",
					url = UserApiDocs.USER_API_URL + "#associate-node"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
			content = @Content(mediaType = MediaType.APPLICATION_FORM_URLENCODED_VALUE,
					schema = @Schema(implementation = NodeAssociationParameters.class)))
	@ApiResponse(responseCode = "200", description = "The new node's details and certificate.",
			content = {
					@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
							schema = @Schema(implementation = NodeAssociationResultResponse.class),
							examples = @ExampleObject(name = "json", summary = "JSON",
									value = NodeApiExamples.ASSOCIATION)),
					@Content(mediaType = MediaType.TEXT_XML_VALUE,
							schema = @Schema(type = "string", description = """
									A `NetworkAssociationDetails` element, with the JSON
									response's properties as attributes."""),
							examples = @ExampleObject(name = "xml", summary = "XML",
									value = NodeApiExamples.ASSOCIATION_XML)) })
	// @formatter:on
	@SuppressWarnings("NullAway") // TODO: remove after WebUtils 1.1 available
	@RequestMapping(method = RequestMethod.POST, value = "/associate.*",
			params = { "username", "confirmationKey" })
	public String confirmNodeAssociation(HttpServletRequest request,
			@Parameter(hidden = true) NetworkAssociationDetails details, Model model) {
		NetworkCertificate receipt = registrationBiz.confirmNodeAssociation(details);
		model.asMap().clear();
		model.addAttribute(MODEL_KEY_RESULT, receipt);
		return WebUtils.resolveViewFromUrlExtension(request, null);
	}

	/**
	 * Confirm a node association
	 *
	 * @param request
	 *        the servlet request
	 * @param details
	 *        the association details
	 * @param model
	 *        the model
	 * @return view name
	 * @since 1.1
	 */
	@SuppressWarnings("NullAway") // TODO: remove after WebUtils 1.1 available
	@RequestMapping(method = RequestMethod.GET, value = "/cert.*",
			params = { "username", "confirmationKey", "keystorePassword" })
	public String getNodeCertificate(HttpServletRequest request, NetworkAssociationDetails details,
			Model model) {
		NetworkCertificate cert = registrationBiz.getNodeCertificate(details);
		model.asMap().clear();
		model.addAttribute(MODEL_KEY_RESULT, cert);
		return WebUtils.resolveViewFromUrlExtension(request, null);
	}

}
