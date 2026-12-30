/* ==================================================================
 * UserCloudIntegrationsOAuthController.java - 10/03/2025 10:37:59 am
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

import static java.util.Collections.emptyList;
import static net.solarnetwork.central.security.AuthorizationException.requireNonNullObject;
import static net.solarnetwork.central.security.SecurityUtils.getCurrentActorUserId;
import static net.solarnetwork.domain.Result.success;
import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.fromMethodCall;
import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;
import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.stream.StreamSupport;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PathVariable;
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
import net.solarnetwork.central.c2c.biz.CloudIntegrationService;
import net.solarnetwork.central.c2c.config.SolarNetCloudIntegrationsConfiguration;
import net.solarnetwork.central.c2c.dao.BasicFilter;
import net.solarnetwork.central.c2c.domain.CloudIntegrationConfiguration;
import net.solarnetwork.central.domain.HttpRequestInfo;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;
import net.solarnetwork.central.reg.web.domain.c2c.CloudIntegrationApiDocs;
import net.solarnetwork.central.reg.web.domain.c2c.CloudIntegrationApiExamples;
import net.solarnetwork.central.reg.web.domain.c2c.CloudIntegrationFindParameters;
import net.solarnetwork.central.reg.web.domain.c2c.CloudServicePropertiesResultResponse;
import net.solarnetwork.central.user.c2c.biz.UserCloudIntegrationsBiz;
import net.solarnetwork.central.web.GlobalExceptionRestController;
import net.solarnetwork.dao.BasicFilterResults;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.domain.Result;
import net.solarnetwork.settings.KeyedSettingSpecifier;

/**
 * Web service API for cloud integrations OAuth management.
 *
 * @author matt
 * @version 1.1
 */
@Profile(SolarNetCloudIntegrationsConfiguration.CLOUD_INTEGRATIONS)
@GlobalExceptionRestController
@RestController("v1CloudIntegrationsOAuthController")
@RequestMapping(value = { "/api/v1/sec/user/c2c/oauth", "/u/sec/c2c/oauth" })
public class UserCloudIntegrationsOAuthController {

	private final UserCloudIntegrationsBiz userCloudIntegrationsBiz;

	/**
	 * Constructor.
	 *
	 * @param userCloudIntegrationsBiz
	 *        the user cloud integrations service
	 */
	public UserCloudIntegrationsOAuthController(
			@Autowired(required = false) UserCloudIntegrationsBiz userCloudIntegrationsBiz) {
		super();
		this.userCloudIntegrationsBiz = userCloudIntegrationsBiz;
	}

	/**
	 * Get the {@link UserCloudIntegrationsBiz}.
	 *
	 * @return the service; never {@code null}
	 * @throws UnsupportedOperationException
	 *         if the service is not available
	 */
	private UserCloudIntegrationsBiz biz() {
		if ( userCloudIntegrationsBiz == null ) {
			throw new UnsupportedOperationException("UserCloudIntegrationsBiz service not available.");
		}
		return userCloudIntegrationsBiz;
	}

	/**
	 * List the actor's configured integrations that require OAuth access token
	 * configuration.
	 *
	 * @param filter
	 *        the search criteria
	 * @return the results
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.INTEGRATION_TAG)
	@Operation(operationId = "cloudIntegrationOauthList",
			summary = "List cloud integrations that need authorization",
			description = """
					List the cloud integrations of the account whose service needs an OAuth access token,
					that match optional search criteria, sorted by ID. The `serviceIdentifier` and
					`serviceIdentifiers` criteria have no effect here.""",
			externalDocs = @ExternalDocumentation(description = "Cloud integrations guide",
					url = UserApiDocs.CLOUD_INTEGRATIONS_GUIDE_URL),
			parameters = {
					@Parameter(name = "filter", description = "The search criteria.",
							schema = @Schema(implementation = CloudIntegrationFindParameters.class),
							style = ParameterStyle.FORM, explode = Explode.TRUE) })
	@ApiResponse(responseCode = "200", description = "The matching cloud integrations.",
			useReturnTypeSchema = true,
			content = @Content(
					examples = @ExampleObject(name = "list", summary = "One cloud integration",
							value = CloudIntegrationApiExamples.INTEGRATION_LIST)))
	// @formatter:on
	@RequestMapping(value = "/integrations", method = RequestMethod.GET)
	public Result<FilterResults<CloudIntegrationConfiguration, UserLongCompositePK>> listOauthCloudIntegrationConfigurations(
			BasicFilter filter) {
		final UserCloudIntegrationsBiz biz = biz();

		// force filter to just integrations that require OAuth access token configuration
		var services = biz.availableIntegrationServices();
		var oauthServiceIdents = StreamSupport.stream(services.spliterator(), false)
				.filter(s -> s.getSettingSpecifiers().stream()
						.filter(ss -> ss instanceof KeyedSettingSpecifier<?> k
								&& CloudIntegrationService.OAUTH_ACCESS_TOKEN_SETTING.equals(k.getKey()))
						.findAny().isPresent())
				.map(s -> s.getId()).toArray(String[]::new);

		if ( oauthServiceIdents.length < 1 ) {
			return success(new BasicFilterResults<>(emptyList()));
		}

		filter.setServiceIdentifiers(oauthServiceIdents);

		var result = biz.listConfigurationsForUser(getCurrentActorUserId(), filter,
				CloudIntegrationConfiguration.class);
		return success(result);
	}

	/**
	 * Generate authorization information for an integration.
	 *
	 * @param integrationId
	 *        the ID of the cloud integration
	 * @param redirectUri
	 *        the redirect URL to use, or {@code null} for the page of the
	 *        SolarUser web application
	 * @param locale
	 *        the desired locale
	 * @return the information
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.INTEGRATION_TAG)
	@Operation(operationId = "cloudIntegrationOauthAuthorizationView",
			summary = "Get an authorization request",
			description = """
					Get the URL to open in a web browser, for a user of the cloud service to allow
					SolarNetwork to use it. This is the first step of the OAuth authorization code flow.
					After the user allowed access, the cloud service opens the redirect URL with a `code`
					and the `state`: use them in the method to get an access token.

					Each request makes a new `state`, and the one before can not be used any more.
					""" + CloudIntegrationApiDocs.UNKNOWN_INTEGRATION_NOTE + "\n"
							+ CloudIntegrationApiDocs.OAUTH_SUPPORT_NOTE,
			externalDocs = @ExternalDocumentation(description = "Cloud integrations guide",
					url = UserApiDocs.CLOUD_INTEGRATIONS_GUIDE_URL))
	@ApiResponse(responseCode = "200", description = "The authorization request.",
			useReturnTypeSchema = true,
			content = @Content(
					examples = @ExampleObject(name = "request", summary = "An authorization request",
							value = CloudIntegrationApiExamples.AUTHORIZATION_REQUEST)))
	// @formatter:on
	@RequestMapping(value = "/integrations/{integrationId}/auth-info", method = RequestMethod.GET)
	public Result<HttpRequestInfo> getOAuthCloudIntegrationAuthorizationInfo(
			@Parameter(description = "The ID of the cloud integration.",
					example = "1") @PathVariable Long integrationId,
			@Parameter(description = """
					The URL the cloud service opens in the web browser after the user allowed access. It
					must be registered with the cloud service. The page of the SolarUser web application
					is used if this is left out.""",
					example = "https://example.com/callback") @RequestParam(value = "redirect_uri",
							required = false) String redirectUri,
			Locale locale) {
		final UserCloudIntegrationsBiz biz = biz();

		var id = new UserLongCompositePK(getCurrentActorUserId(), integrationId);
		var integration = biz.configurationForId(id, CloudIntegrationConfiguration.class);
		var service = requireNonNullObject(biz.integrationService(integration.getServiceIdentifier()),
				integration.getServiceIdentifier());

		URI redirect = (redirectUri != null ? URI.create(redirectUri)
				: fromMethodCall(
						on(net.solarnetwork.central.reg.web.UserCloudIntegrationsOAuthController.class)
								.handleOAuthAuthCode(null, Locale.getDefault()))
										.buildAndExpand(integrationId).toUri());

		var result = service.authorizationRequestInfo(integration, redirect, locale);
		return success(result);
	}

	/**
	 * Get an OAuth access token for a given authorization code.
	 *
	 * <p>
	 * The
	 * {@link #getOAuthCloudIntegrationAuthorizationInfo(Long, String, Locale)}
	 * method must have been invoked before this method, to obtain the necessary
	 * {@code state} value. The token details are automatically saved on the
	 * integration. The tokens themselves are not returned: like in all other
	 * methods, only a hash of sensitive values is.
	 * </p>
	 *
	 * @param integrationId
	 *        the ID of the cloud integration
	 * @param code
	 *        the code value returned from the OAuth authorization provider
	 * @param state
	 *        the state value of the authorization request
	 * @param redirectUri
	 *        the redirect URL to use, or {@code null} for the page of the
	 *        SolarUser web application
	 * @param locale
	 *        the desired locale
	 * @return the saved token details, with sensitive values hashed
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.INTEGRATION_TAG)
	@Operation(operationId = "cloudIntegrationOauthTokenSave",
			summary = "Get and save an access token",
			description = """
					Get an access token from the cloud service, and save it in the settings of the cloud
					integration. This is the last step of the OAuth authorization code flow. A `code` can
					be used once.

					The response has the settings that were saved. The tokens are not given: a hash that
					starts with `{SSHA-256}` shows that one is saved.
					""" + CloudIntegrationApiDocs.UNKNOWN_INTEGRATION_NOTE + "\n"
							+ CloudIntegrationApiDocs.OAUTH_SUPPORT_NOTE + """

					An error of the cloud service gets a `422` response.

					""" + CloudIntegrationApiDocs.INTEGRATION_POLICY_NOTE,
			externalDocs = @ExternalDocumentation(description = "Cloud integrations guide",
					url = UserApiDocs.CLOUD_INTEGRATIONS_GUIDE_URL))
	@ApiResponse(responseCode = "200", description = "The saved settings.", content = {
			@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					schema = @Schema(implementation = CloudServicePropertiesResultResponse.class),
					examples = @ExampleObject(name = "token", summary = "The saved tokens",
							value = CloudIntegrationApiExamples.AUTHORIZATION_TOKEN)),
			@Content(mediaType = MediaType.APPLICATION_CBOR_VALUE,
					schema = @Schema(implementation = CloudServicePropertiesResultResponse.class)) })
	// @formatter:on
	@RequestMapping(value = "/integrations/{integrationId}/auth-token", method = RequestMethod.POST)
	public Result<Map<String, ?>> getOAuthTokenForAuthCode(
			@Parameter(description = "The ID of the cloud integration.",
					example = "1") @PathVariable Long integrationId,
			@Parameter(
					description = "The `code` query parameter the cloud service added to the redirect URL.",
					example = "abc123") @RequestParam("code") String code,
			@Parameter(
					description = "The `state` query parameter the cloud service added to the redirect URL.",
					example = "1,w74ATBWaLtbCKZW") @RequestParam("state") String state,
			@Parameter(description = "The same value as in the request for the authorization request.",
					example = "https://example.com/callback") @RequestParam(name = "redirect_uri",
							required = false) String redirectUri,
			Locale locale) {
		final UserCloudIntegrationsBiz biz = biz();

		var id = new UserLongCompositePK(getCurrentActorUserId(), integrationId);
		var uri = (redirectUri != null ? URI.create(redirectUri)
				: fromMethodCall(
						on(net.solarnetwork.central.reg.web.UserCloudIntegrationsOAuthController.class)
								.handleOAuthAuthCode(null, Locale.getDefault()))
										.buildAndExpand(integrationId).toUri());

		var params = Map.of(CloudIntegrationService.AUTHORIZATION_CODE_PARAM, code,
				CloudIntegrationService.AUTHORIZATION_STATE_PARAM, state,
				CloudIntegrationService.REDIRECT_URI_PARAM, uri);

		Map<String, ?> token = biz.fetchIntegrationAccessToken(id, params, locale);

		CloudIntegrationConfiguration saved = biz.mergeConfigurationServiceProperties(id, token,
				CloudIntegrationConfiguration.class);

		// return the saved settings, so sensitive values like the tokens are not exposed
		Map<String, Object> result = new LinkedHashMap<>(token.size());
		if ( saved.getServiceProperties() != null ) {
			result.putAll(saved.getServiceProperties());
			result.keySet().retainAll(token.keySet());
		}
		return success(result);
	}

}
