/* ==================================================================
 * UserOscpController.java - 15/08/2022 3:01:10 pm
 *
 * Copyright 2022 SolarNetwork.net Dev Team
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

import static net.solarnetwork.central.oscp.config.SolarNetOscpConfiguration.OSCP_V20;
import static net.solarnetwork.central.web.WebUtils.uriWithoutHost;
import static net.solarnetwork.domain.Result.success;
import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;
import static org.springframework.web.bind.annotation.RequestMethod.DELETE;
import static org.springframework.web.bind.annotation.RequestMethod.GET;
import static org.springframework.web.bind.annotation.RequestMethod.POST;
import static org.springframework.web.bind.annotation.RequestMethod.PUT;
import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.fromMethodCall;
import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;
import java.net.URI;
import java.util.Collection;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;
import io.swagger.v3.oas.annotations.ExternalDocumentation;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import net.solarnetwork.central.oscp.domain.AssetConfiguration;
import net.solarnetwork.central.oscp.domain.CapacityGroupConfiguration;
import net.solarnetwork.central.oscp.domain.CapacityGroupSettings;
import net.solarnetwork.central.oscp.domain.CapacityOptimizerConfiguration;
import net.solarnetwork.central.oscp.domain.CapacityProviderConfiguration;
import net.solarnetwork.central.oscp.domain.UserSettings;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;
import net.solarnetwork.central.reg.web.domain.oscp.OscpApiDocs;
import net.solarnetwork.central.reg.web.domain.oscp.OscpApiExamples;
import net.solarnetwork.central.security.SecurityUtils;
import net.solarnetwork.central.user.oscp.biz.UserOscpBiz;
import net.solarnetwork.central.user.oscp.domain.AssetConfigurationInput;
import net.solarnetwork.central.user.oscp.domain.CapacityGroupConfigurationInput;
import net.solarnetwork.central.user.oscp.domain.CapacityGroupSettingsInput;
import net.solarnetwork.central.user.oscp.domain.CapacityOptimizerConfigurationInput;
import net.solarnetwork.central.user.oscp.domain.CapacityProviderConfigurationInput;
import net.solarnetwork.central.user.oscp.domain.UserSettingsInput;
import net.solarnetwork.central.web.GlobalExceptionRestController;
import net.solarnetwork.central.web.domain.ApiExamples;
import net.solarnetwork.central.web.domain.ResultResponse;
import net.solarnetwork.domain.Result;

/**
 * Web service API for OSCP management.
 *
 * @author matt
 * @version 1.2
 */
@Profile(OSCP_V20)
@GlobalExceptionRestController
@RestController("v1OscpController")
@RequestMapping(value = { "/api/v1/sec/user/oscp", "/u/sec/oscp" })
// @formatter:off
@Tag(name = "oscp", description = """
		Methods to manage the systems that SolarNetwork works with through the Open Smart Charging Protocol
		(OSCP) 2.0, to balance the load of an electricity grid. SolarNetwork is the flexibility provider.

		- A **capacity provider** sends forecasts of the capacity that can be used.
		- A **capacity optimizer** gets these forecasts, and decides what to do with them.
		- A **capacity group** joins one of each, and says how often they get measurements.
		- An **asset** of a group is a datum stream to get measurements from, of a charger for example.
		- The **settings** are how forecasts and heartbeats are saved as datum, for the account and for
		  single groups.

		To send OSCP messages to a capacity provider, queue an instruction with the `OSCP_v20` topic: see
		[OSCP instructions](""" + UserApiDocs.OSCP_INSTRUCTIONS_URL + """
		).

		The enumerated values are explained in [OSCP enumerated types](""" + UserApiDocs.OSCP_ENUMERATED_TYPES_URL + """
		).

		The account needs the `ROLE_OSCP` authority for these methods, which SolarNetwork grants on
		request. Without it, they get a `403` response.

		""" + UserApiDocs.UNRESTRICTED_TOKEN_NOTE
				+ " The same is true for instructions with the `OSCP_v20` topic.",
		externalDocs = @ExternalDocumentation(description = "OSCP guide",
				url = UserApiDocs.OSCP_GUIDE_URL))
// @formatter:on
public class UserOscpController {

	private final UserOscpBiz userOscpBiz;

	/**
	 * Constructor.
	 *
	 * @param userOscpBiz
	 *        the user OSCP service
	 */
	public UserOscpController(@Autowired(required = false) UserOscpBiz userOscpBiz) {
		super();
		this.userOscpBiz = userOscpBiz;
	}

	/**
	 * Get the {@link UserOscpBiz}.
	 *
	 * @return the service; never {@code null}
	 * @throws UnsupportedOperationException
	 *         if the service is not available
	 */
	private UserOscpBiz userOscpBiz() {
		if ( userOscpBiz == null ) {
			throw new UnsupportedOperationException("OSCP service not available.");
		}
		return userOscpBiz;
	}

	/**
	 * Update a user settings for the current user.
	 *
	 * @param input
	 *        the input
	 * @return the configuration
	 */
	// @formatter:off
	@Operation(operationId = "oscpSettingsUpdate",
			summary = "Save account settings",
			description = """
					Save the OSCP settings of the account, which replace all of those it has. Capacity groups
					without settings of their own use them.
					""" + OscpApiDocs.NODE_NOTE,
			externalDocs = @ExternalDocumentation(description = "User Settings update",
					url = UserApiDocs.OSCP_API_URL + "#user-settings-update"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "settings", summary = "Settings",
							value = OscpApiExamples.SETTINGS_INPUT)))
	@ApiResponse(responseCode = "200", description = "The saved settings.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "settings", summary = "Settings",
					value = OscpApiExamples.SETTINGS)))
	// @formatter:on
	@RequestMapping(method = PUT, value = "/settings", consumes = APPLICATION_JSON_VALUE)
	public Result<UserSettings> updateUserSettings(@Valid @RequestBody UserSettingsInput input) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		UserSettings result = userOscpBiz().updateUserSettings(userId, input);
		return success(result);
	}

	/**
	 * View the user settings.
	 *
	 * @return the settings
	 */
	// @formatter:off
	@Operation(operationId = "oscpSettingsView",
			summary = "View account settings",
			description = """
					View the OSCP settings of the account. Without any the response has no `data`, and no OSCP
					datum are saved for capacity groups without settings of their own.""",
			externalDocs = @ExternalDocumentation(description = "User Settings view",
					url = UserApiDocs.OSCP_API_URL + "#user-settings-view"))
	@ApiResponse(responseCode = "200", description = "The settings.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "settings", summary = "Settings",
					value = OscpApiExamples.SETTINGS)))
	// @formatter:on
	@RequestMapping(method = RequestMethod.GET, value = "/settings")
	public Result<UserSettings> viewUserSettings() {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		return success(userOscpBiz().settingsForUser(userId));
	}

	/**
	 * Delete the user settings.
	 *
	 * @return the result
	 */
	// @formatter:off
	@Operation(operationId = "oscpSettingsDelete",
			summary = "Delete account settings",
			description = """
					Delete the OSCP settings of the account.
					""" + OscpApiDocs.DELETE_UNKNOWN_NOTE,
			externalDocs = @ExternalDocumentation(description = "User Settings delete",
					url = UserApiDocs.OSCP_API_URL + "#user-settings-delete"))
	@ApiResponse(responseCode = "200", description = "The settings were deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(method = RequestMethod.DELETE, value = "/settings")
	public Result<Void> deleteUserSettings() {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		userOscpBiz().deleteUserSettings(userId);
		return success();
	}

	/**
	 * Get all available capacity provider configurations for the current user.
	 *
	 * @return the configurations
	 */
	// @formatter:off
	@Operation(operationId = "oscpCapacityProviderList",
			summary = "List capacity providers",
			description = """
					List the capacity providers of the account, sorted by ID.""",
			externalDocs = @ExternalDocumentation(description = "Capacity Providers list",
					url = UserApiDocs.OSCP_API_URL + "#capacity-providers-list"))
	@ApiResponse(responseCode = "200", description = "The capacity providers.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "list", summary = "One capacity provider",
					value = OscpApiExamples.PROVIDER_LIST)))
	// @formatter:on
	@RequestMapping(method = GET, value = "/capacity-providers")
	public Result<Collection<CapacityProviderConfiguration>> availableCapacityProviders() {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		Collection<CapacityProviderConfiguration> list = userOscpBiz().capacityProvidersForUser(userId);
		return success(list);
	}

	/**
	 * Create a new capacity provider configuration for the current user.
	 *
	 * @return the configuration
	 */
	// @formatter:off
	@Operation(operationId = "oscpCapacityProviderCreate",
			summary = "Create a capacity provider",
			description = """
					Create a capacity provider, for SolarNetwork to exchange OSCP messages with.
					""" + OscpApiDocs.CREATE_SYSTEM_NOTE,
			externalDocs = @ExternalDocumentation(description = "Capacity Providers create",
					url = UserApiDocs.OSCP_API_URL + "#capacity-providers-create"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "provider", summary = "A capacity provider that uses OAuth",
							value = OscpApiExamples.PROVIDER_INPUT)))
	@ApiResponse(responseCode = "201", description = "The created capacity provider, with its ID and token.", useReturnTypeSchema = true,
			headers = @Header(name = "Location", description = "The path of the created capacity provider.",
					schema = @Schema(type = "string",
							example = "/solaruser/api/v1/sec/user/oscp/capacity-providers/1")),
			content = @Content(examples = @ExampleObject(name = "provider", summary = "A capacity provider",
					value = OscpApiExamples.PROVIDER_CREATED)))
	// @formatter:on
	@RequestMapping(method = POST, value = "/capacity-providers", consumes = APPLICATION_JSON_VALUE)
	public ResponseEntity<Result<CapacityProviderConfiguration>> createCapacityProvider(
			@Valid @RequestBody CapacityProviderConfigurationInput input) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		CapacityProviderConfiguration result = userOscpBiz().createCapacityProvider(userId, input);
		URI loc = uriWithoutHost(
				fromMethodCall(on(UserOscpController.class).getCapacityProvider(result.getEntityId())));
		return ResponseEntity.created(loc).body(success(result));
	}

	/**
	 * Get a capacity provider configuration for the current user.
	 *
	 * @return the configuration
	 */
	// @formatter:off
	@Operation(operationId = "oscpCapacityProviderView",
			summary = "View a capacity provider",
			description = """
					View a capacity provider.
					""" + OscpApiDocs.UNKNOWN_PROVIDER_NOTE,
			externalDocs = @ExternalDocumentation(description = "Capacity Providers view",
					url = UserApiDocs.OSCP_API_URL + "#capacity-providers-view"))
	@ApiResponse(responseCode = "200", description = "The capacity provider.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "provider", summary = "A capacity provider",
					value = OscpApiExamples.PROVIDER)))
	// @formatter:on
	@RequestMapping(method = GET, value = "/capacity-providers/{providerId}")
	public Result<CapacityProviderConfiguration> getCapacityProvider(
			@Parameter(description = "The ID of the capacity provider to view.",
					example = "1") @PathVariable Long providerId) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		CapacityProviderConfiguration result = userOscpBiz().capacityProviderForUser(userId, providerId);
		return success(result);
	}

	/**
	 * Update a capacity provider configuration for the current user.
	 *
	 * @return the configuration
	 */
	// @formatter:off
	@Operation(operationId = "oscpCapacityProviderUpdate",
			summary = "Update a capacity provider",
			description = """
					Replace a capacity provider with the complete one given.
					""" + OscpApiDocs.UPDATE_SYSTEM_NOTE + "\n\n"
					+ OscpApiDocs.UNKNOWN_PROVIDER_NOTE,
			externalDocs = @ExternalDocumentation(description = "Capacity Providers update",
					url = UserApiDocs.OSCP_API_URL + "#capacity-providers-update"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "provider", summary = "A capacity provider that uses OAuth",
							value = OscpApiExamples.PROVIDER_INPUT)))
	@ApiResponse(responseCode = "200", description = "The saved capacity provider.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "provider", summary = "A capacity provider",
					value = OscpApiExamples.PROVIDER)))
	// @formatter:on
	@RequestMapping(method = PUT, value = "/capacity-providers/{providerId}",
			consumes = APPLICATION_JSON_VALUE)
	public Result<CapacityProviderConfiguration> updateCapacityProvider(
			@Parameter(description = "The ID of the capacity provider to update.",
					example = "1") @PathVariable Long providerId,
			@Valid @RequestBody CapacityProviderConfigurationInput input) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		CapacityProviderConfiguration result = userOscpBiz().updateCapacityProvider(userId, providerId,
				input);
		return success(result);
	}

	/**
	 * Delete a capacity provider configuration for the current user.
	 *
	 * @return the configuration
	 */
	// @formatter:off
	@Operation(operationId = "oscpCapacityProviderDelete",
			summary = "Delete a capacity provider",
			description = """
					Delete a capacity provider, with **the capacity groups that use it**, their settings, and
					their assets. The system can not authenticate in SolarNetwork any more.
					""" + OscpApiDocs.DELETE_UNKNOWN_NOTE,
			externalDocs = @ExternalDocumentation(description = "Capacity Providers delete",
					url = UserApiDocs.OSCP_API_URL + "#capacity-providers-delete"))
	@ApiResponse(responseCode = "200", description = "The capacity provider was deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(method = DELETE, value = "/capacity-providers/{providerId}")
	public Result<Void> deleteCapacityProvider(
			@Parameter(description = "The ID of the capacity provider to delete.",
					example = "1") @PathVariable Long providerId) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		userOscpBiz().deleteCapacityProvider(userId, providerId);
		return success();
	}

	/**
	 * Get all available capacity optimizer configurations for the current user.
	 *
	 * @return the configurations
	 */
	// @formatter:off
	@Operation(operationId = "oscpCapacityOptimizerList",
			summary = "List capacity optimizers",
			description = """
					List the capacity optimizers of the account, sorted by ID.""",
			externalDocs = @ExternalDocumentation(description = "Capacity Optimizers list",
					url = UserApiDocs.OSCP_API_URL + "#capacity-optimizers-list"))
	@ApiResponse(responseCode = "200", description = "The capacity optimizers.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "list", summary = "One capacity optimizer",
					value = OscpApiExamples.OPTIMIZER_LIST)))
	// @formatter:on
	@RequestMapping(method = GET, value = "/capacity-optimizers")
	public Result<Collection<CapacityOptimizerConfiguration>> availableCapacityOptimizers() {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		Collection<CapacityOptimizerConfiguration> list = userOscpBiz()
				.capacityOptimizersForUser(userId);
		return success(list);
	}

	/**
	 * Create a new capacity optimizer configuration for the current user.
	 *
	 * @return the configuration
	 */
	// @formatter:off
	@Operation(operationId = "oscpCapacityOptimizerCreate",
			summary = "Create a capacity optimizer",
			description = """
					Create a capacity optimizer, for SolarNetwork to exchange OSCP messages with.
					""" + OscpApiDocs.CREATE_SYSTEM_NOTE,
			externalDocs = @ExternalDocumentation(description = "Capacity Optimizers create",
					url = UserApiDocs.OSCP_API_URL + "#capacity-optimizers-create"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "optimizer", summary = "A capacity optimizer that uses OAuth",
							value = OscpApiExamples.OPTIMIZER_INPUT)))
	@ApiResponse(responseCode = "201", description = "The created capacity optimizer, with its ID and token.", useReturnTypeSchema = true,
			headers = @Header(name = "Location", description = "The path of the created capacity optimizer.",
					schema = @Schema(type = "string",
							example = "/solaruser/api/v1/sec/user/oscp/capacity-optimizers/2")),
			content = @Content(examples = @ExampleObject(name = "optimizer", summary = "A capacity optimizer",
					value = OscpApiExamples.OPTIMIZER_CREATED)))
	// @formatter:on
	@RequestMapping(method = POST, value = "/capacity-optimizers", consumes = APPLICATION_JSON_VALUE)
	public ResponseEntity<Result<CapacityOptimizerConfiguration>> createCapacityOptimizer(
			@Valid @RequestBody CapacityOptimizerConfigurationInput input) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		CapacityOptimizerConfiguration result = userOscpBiz().createCapacityOptimizer(userId, input);
		URI loc = uriWithoutHost(
				fromMethodCall(on(UserOscpController.class).getCapacityOptimizer(result.getEntityId())));
		return ResponseEntity.created(loc).body(success(result));
	}

	/**
	 * Get a capacity optimizer configuration for the current user.
	 *
	 * @return the configuration
	 */
	// @formatter:off
	@Operation(operationId = "oscpCapacityOptimizerView",
			summary = "View a capacity optimizer",
			description = """
					View a capacity optimizer.
					""" + OscpApiDocs.UNKNOWN_OPTIMIZER_NOTE,
			externalDocs = @ExternalDocumentation(description = "Capacity Optimizers view",
					url = UserApiDocs.OSCP_API_URL + "#capacity-optimizers-view"))
	@ApiResponse(responseCode = "200", description = "The capacity optimizer.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "optimizer", summary = "A capacity optimizer",
					value = OscpApiExamples.OPTIMIZER)))
	// @formatter:on
	@RequestMapping(method = GET, value = "/capacity-optimizers/{optimizerId}")
	public Result<CapacityOptimizerConfiguration> getCapacityOptimizer(
			@Parameter(description = "The ID of the capacity optimizer to view.",
					example = "2") @PathVariable Long optimizerId) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		CapacityOptimizerConfiguration result = userOscpBiz().capacityOptimizerForUser(userId,
				optimizerId);
		return success(result);
	}

	/**
	 * Update a capacity optimizer configuration for the current user.
	 *
	 * @return the configuration
	 */
	// @formatter:off
	@Operation(operationId = "oscpCapacityOptimizerUpdate",
			summary = "Update a capacity optimizer",
			description = """
					Replace a capacity optimizer with the complete one given.
					""" + OscpApiDocs.UPDATE_SYSTEM_NOTE + "\n\n"
					+ OscpApiDocs.UNKNOWN_OPTIMIZER_NOTE,
			externalDocs = @ExternalDocumentation(description = "Capacity Optimizers update",
					url = UserApiDocs.OSCP_API_URL + "#capacity-optimizers-update"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "optimizer", summary = "A capacity optimizer that uses OAuth",
							value = OscpApiExamples.OPTIMIZER_INPUT)))
	@ApiResponse(responseCode = "200", description = "The saved capacity optimizer.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "optimizer", summary = "A capacity optimizer",
					value = OscpApiExamples.OPTIMIZER)))
	// @formatter:on
	@RequestMapping(method = PUT, value = "/capacity-optimizers/{optimizerId}",
			consumes = APPLICATION_JSON_VALUE)
	public Result<CapacityOptimizerConfiguration> updateCapacityOptimizer(
			@Parameter(description = "The ID of the capacity optimizer to update.",
					example = "2") @PathVariable Long optimizerId,
			@Valid @RequestBody CapacityOptimizerConfigurationInput input) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		CapacityOptimizerConfiguration result = userOscpBiz().updateCapacityOptimizer(userId,
				optimizerId, input);
		return success(result);
	}

	/**
	 * Delete a capacity optimizer configuration for the current user.
	 *
	 * @return the configuration
	 */
	// @formatter:off
	@Operation(operationId = "oscpCapacityOptimizerDelete",
			summary = "Delete a capacity optimizer",
			description = """
					Delete a capacity optimizer, with **the capacity groups that use it**, their settings, and
					their assets. The system can not authenticate in SolarNetwork any more.
					""" + OscpApiDocs.DELETE_UNKNOWN_NOTE,
			externalDocs = @ExternalDocumentation(description = "Capacity Optimizers delete",
					url = UserApiDocs.OSCP_API_URL + "#capacity-optimizers-delete"))
	@ApiResponse(responseCode = "200", description = "The capacity optimizer was deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(method = DELETE, value = "/capacity-optimizers/{optimizerId}")
	public Result<Void> deleteCapacityOptimizer(
			@Parameter(description = "The ID of the capacity optimizer to delete.",
					example = "2") @PathVariable Long optimizerId) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		userOscpBiz().deleteCapacityOptimizer(userId, optimizerId);
		return success();
	}

	/**
	 * Get all available capacity group configurations for the current user.
	 *
	 * @return the configurations
	 */
	// @formatter:off
	@Operation(operationId = "oscpCapacityGroupList",
			summary = "List capacity groups",
			description = """
					List the capacity groups of the account, sorted by ID.""",
			externalDocs = @ExternalDocumentation(description = "Capacity Groups list",
					url = UserApiDocs.OSCP_API_URL + "#capacity-groups-list"))
	@ApiResponse(responseCode = "200", description = "The capacity groups.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "list", summary = "One capacity group",
					value = OscpApiExamples.GROUP_LIST)))
	// @formatter:on
	@RequestMapping(method = GET, value = "/capacity-groups")
	public Result<Collection<CapacityGroupConfiguration>> availableCapacityGroups() {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		Collection<CapacityGroupConfiguration> list = userOscpBiz().capacityGroupsForUser(userId);
		return success(list);
	}

	/**
	 * Create a new capacity group configuration for the current user.
	 *
	 * @return the configuration
	 */
	// @formatter:off
	@Operation(operationId = "oscpCapacityGroupCreate",
			summary = "Create a capacity group",
			description = """
					Create a capacity group, for a capacity provider and a capacity optimizer of the account. An
					`identifier` that the account already has gets a `422` response, with the code `DAO.00101`,
					and a provider or optimizer that does not exist one with the code `DAO.00105`.""",
			externalDocs = @ExternalDocumentation(description = "Capacity Groups create",
					url = UserApiDocs.OSCP_API_URL + "#capacity-groups-create"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "group", summary = "A capacity group",
							value = OscpApiExamples.GROUP_INPUT)))
	@ApiResponse(responseCode = "201", description = "The created capacity group, with its ID.", useReturnTypeSchema = true,
			headers = @Header(name = "Location", description = "The path of the created capacity group.",
					schema = @Schema(type = "string",
							example = "/solaruser/api/v1/sec/user/oscp/capacity-groups/1")),
			content = @Content(examples = @ExampleObject(name = "group", summary = "A capacity group",
					value = OscpApiExamples.GROUP)))
	// @formatter:on
	@RequestMapping(method = POST, value = "/capacity-groups", consumes = APPLICATION_JSON_VALUE)
	public ResponseEntity<Result<CapacityGroupConfiguration>> createCapacityGroup(
			@Valid @RequestBody CapacityGroupConfigurationInput input) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		CapacityGroupConfiguration result = userOscpBiz().createCapacityGroup(userId, input);
		URI loc = uriWithoutHost(
				fromMethodCall(on(UserOscpController.class).getCapacityGroup(result.getEntityId())));
		return ResponseEntity.created(loc).body(success(result));
	}

	/**
	 * Get a capacity group for the current user.
	 *
	 * @return the configuration
	 */
	// @formatter:off
	@Operation(operationId = "oscpCapacityGroupView",
			summary = "View a capacity group",
			description = """
					View a capacity group.
					""" + OscpApiDocs.UNKNOWN_GROUP_NOTE,
			externalDocs = @ExternalDocumentation(description = "Capacity Groups view",
					url = UserApiDocs.OSCP_API_URL + "#capacity-groups-view"))
	@ApiResponse(responseCode = "200", description = "The capacity group.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "group", summary = "A capacity group",
					value = OscpApiExamples.GROUP)))
	// @formatter:on
	@RequestMapping(method = GET, value = "/capacity-groups/{groupId}")
	public Result<CapacityGroupConfiguration> getCapacityGroup(
			@Parameter(description = "The ID of the capacity group to view.",
					example = "1") @PathVariable Long groupId) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		CapacityGroupConfiguration result = userOscpBiz().capacityGroupForUser(userId, groupId);
		return success(result);
	}

	/**
	 * Update a capacity group for the current user.
	 *
	 * @return the configuration
	 */
	// @formatter:off
	@Operation(operationId = "oscpCapacityGroupUpdate",
			summary = "Update a capacity group",
			description = """
					Replace a capacity group with the complete one given.
					""" + OscpApiDocs.UNKNOWN_GROUP_NOTE,
			externalDocs = @ExternalDocumentation(description = "Capacity Groups update",
					url = UserApiDocs.OSCP_API_URL + "#capacity-groups-update"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "group", summary = "A capacity group",
							value = OscpApiExamples.GROUP_INPUT)))
	@ApiResponse(responseCode = "200", description = "The saved capacity group.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "group", summary = "A capacity group",
					value = OscpApiExamples.GROUP)))
	// @formatter:on
	@RequestMapping(method = PUT, value = "/capacity-groups/{groupId}",
			consumes = APPLICATION_JSON_VALUE)
	public Result<CapacityGroupConfiguration> updateCapacityGroup(
			@Parameter(description = "The ID of the capacity group to update.",
					example = "1") @PathVariable Long groupId,
			@Valid @RequestBody CapacityGroupConfigurationInput input) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		CapacityGroupConfiguration result = userOscpBiz().updateCapacityGroup(userId, groupId, input);
		return success(result);
	}

	/**
	 * Delete a capacity group configuration for the current user.
	 *
	 * @return the configuration
	 */
	// @formatter:off
	@Operation(operationId = "oscpCapacityGroupDelete",
			summary = "Delete a capacity group",
			description = """
					Delete a capacity group, with its settings and assets.
					""" + OscpApiDocs.DELETE_UNKNOWN_NOTE,
			externalDocs = @ExternalDocumentation(description = "Capacity Groups delete",
					url = UserApiDocs.OSCP_API_URL + "#capacity-groups-delete"))
	@ApiResponse(responseCode = "200", description = "The capacity group was deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(method = DELETE, value = "/capacity-groups/{groupId}")
	public Result<Void> deleteCapacityGroup(
			@Parameter(description = "The ID of the capacity group to delete.",
					example = "1") @PathVariable Long groupId) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		userOscpBiz().deleteCapacityGroup(userId, groupId);
		return success();
	}

	/**
	 * Get all available capacity group settings for the current user.
	 *
	 * @return the capacity group settings
	 */
	// @formatter:off
	@Operation(operationId = "oscpCapacityGroupSettingsList",
			summary = "List capacity group settings",
			description = """
					List the settings of all capacity groups of the account that have their own.""",
			externalDocs = @ExternalDocumentation(description = "Capacity Groups Settings list",
					url = UserApiDocs.OSCP_API_URL + "#capacity-groups-settings-list"))
	@ApiResponse(responseCode = "200", description = "The capacity group settings.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "list", summary = "Settings of one group",
					value = OscpApiExamples.GROUP_SETTINGS_LIST)))
	// @formatter:on
	@RequestMapping(method = RequestMethod.GET, value = "/capacity-groups/settings")
	public Result<Collection<CapacityGroupSettings>> availableCapacityGroupSettings() {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		Collection<CapacityGroupSettings> list = userOscpBiz().capacityGroupSettingsForUser(userId);
		return success(list);
	}

	/**
	 * Update a capacity group settings for the current user.
	 *
	 * @param groupId
	 *        the capacity group ID of the settings to update
	 * @param input
	 *        the input
	 * @return the configuration
	 */
	// @formatter:off
	@Operation(operationId = "oscpCapacityGroupSettingsUpdate",
			summary = "Save capacity group settings",
			description = """
					Save the settings of a capacity group, which replace all of those it has. The group uses
					them in place of the settings of the account.
					""" + OscpApiDocs.NODE_NOTE + "\n\n"
					+ OscpApiDocs.UNKNOWN_GROUP_NOTE,
			externalDocs = @ExternalDocumentation(description = "Capacity Groups Settings update",
					url = UserApiDocs.OSCP_API_URL + "#capacity-groups-settings-update"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "settings", summary = "Settings of one group",
							value = OscpApiExamples.SETTINGS_INPUT)))
	@ApiResponse(responseCode = "200", description = "The saved settings.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "settings", summary = "Settings of one group",
					value = OscpApiExamples.GROUP_SETTINGS)))
	// @formatter:on
	@RequestMapping(method = PUT, value = "/capacity-groups/{groupId}/settings",
			consumes = APPLICATION_JSON_VALUE)
	public Result<CapacityGroupSettings> updateCapacityGroupSettings(
			@Parameter(description = "The ID of the capacity group to save the settings of.",
					example = "1") @PathVariable Long groupId,
			@Valid @RequestBody CapacityGroupSettingsInput input) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		CapacityGroupSettings result = userOscpBiz().updateCapacityGroupSettings(userId, groupId, input);
		return success(result);
	}

	/**
	 * View a specific capacity group settings.
	 *
	 * @param groupId
	 *        the ID of the capacity group settings to view
	 * @return the settings
	 */
	// @formatter:off
	@Operation(operationId = "oscpCapacityGroupSettingsView",
			summary = "View capacity group settings",
			description = """
					View the settings of a capacity group.
					""" + OscpApiDocs.UNKNOWN_GROUP_SETTINGS_NOTE,
			externalDocs = @ExternalDocumentation(description = "Capacity Groups Settings view",
					url = UserApiDocs.OSCP_API_URL + "#capacity-groups-settings-view"))
	@ApiResponse(responseCode = "200", description = "The settings.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "settings", summary = "Settings of one group",
					value = OscpApiExamples.GROUP_SETTINGS)))
	// @formatter:on
	@RequestMapping(method = RequestMethod.GET, value = "/capacity-groups/{groupId}/settings")
	public Result<CapacityGroupSettings> viewCapacityGroupSettings(
			@Parameter(description = "The ID of the capacity group to view the settings of.",
					example = "1") @PathVariable Long groupId) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		return success(userOscpBiz().capacityGroupSettingsForUser(userId, groupId));
	}

	/**
	 * Delete a specific capacity group settings.
	 *
	 * @param groupId
	 *        the ID of the capacity group settings to delete
	 * @return the result
	 */
	// @formatter:off
	@Operation(operationId = "oscpCapacityGroupSettingsDelete",
			summary = "Delete capacity group settings",
			description = """
					Delete the settings of a capacity group. The group uses those of the account then.
					""" + OscpApiDocs.DELETE_UNKNOWN_NOTE,
			externalDocs = @ExternalDocumentation(description = "Capacity Groups Settings delete",
					url = UserApiDocs.OSCP_API_URL + "#capacity-groups-settings-delete"))
	@ApiResponse(responseCode = "200", description = "The settings were deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(method = RequestMethod.DELETE, value = "/capacity-groups/{groupId}/settings")
	public Result<Void> deleteCapacityGroupSettings(
			@Parameter(description = "The ID of the capacity group to delete the settings of.",
					example = "1") @PathVariable Long groupId) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		userOscpBiz().deleteCapacityGroupSettings(userId, groupId);
		return success();
	}

	/**
	 * Get all available asset configurations within a given capacity group for
	 * the current user.
	 *
	 * @return the configurations
	 */
	// @formatter:off
	@Operation(operationId = "oscpCapacityGroupAssetList",
			summary = "List assets of a capacity group",
			description = """
					List the assets of a capacity group, sorted by ID. A capacity group that does not exist has
					none.""",
			externalDocs = @ExternalDocumentation(description = "Capacity Groups Assets list",
					url = UserApiDocs.OSCP_API_URL + "#capacity-groups-assets-list"))
	@ApiResponse(responseCode = "200", description = "The assets.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "list", summary = "One asset",
					value = OscpApiExamples.ASSET_LIST)))
	// @formatter:on
	@RequestMapping(method = GET, value = "/capacity-groups/{groupId}/assets")
	public Result<Collection<AssetConfiguration>> availableCapacityGroupAssets(
			@Parameter(description = "The ID of the capacity group to list the assets of.",
					example = "1") @PathVariable Long groupId) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		Collection<AssetConfiguration> list = userOscpBiz().assetsForUserCapacityGroup(userId, groupId);
		return success(list);
	}

	/**
	 * Create a new asset configuration for the current user.
	 *
	 * @return the configuration
	 */
	// @formatter:off
	@Operation(operationId = "oscpAssetCreate",
			summary = "Create an asset",
			description = """
					Create an asset in a capacity group, to send measurements of a datum stream to the capacity
					provider or the capacity optimizer. An `identifier` that the group already has gets a `422`
					response, with the code `DAO.00101`, and a group that does not exist one with the code
					`DAO.00105`.
					""" + OscpApiDocs.NODE_NOTE,
			externalDocs = @ExternalDocumentation(description = "Assets create",
					url = UserApiDocs.OSCP_API_URL + "#assets-create"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "asset", summary = "A charger",
							value = OscpApiExamples.ASSET_INPUT)))
	@ApiResponse(responseCode = "201", description = "The created asset, with its ID.", useReturnTypeSchema = true,
			headers = @Header(name = "Location", description = "The path of the created asset.",
					schema = @Schema(type = "string",
							example = "/solaruser/api/v1/sec/user/oscp/assets/1")),
			content = @Content(examples = @ExampleObject(name = "asset", summary = "A charger",
					value = OscpApiExamples.ASSET)))
	// @formatter:on
	@RequestMapping(method = POST, value = "/assets", consumes = APPLICATION_JSON_VALUE)
	public ResponseEntity<Result<AssetConfiguration>> createAsset(
			@Valid @RequestBody AssetConfigurationInput input) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		AssetConfiguration result = userOscpBiz().createAsset(userId, input);
		URI loc = uriWithoutHost(
				fromMethodCall(on(UserOscpController.class).getAsset(result.getEntityId())));
		return ResponseEntity.created(loc).body(success(result));
	}

	/**
	 * Get an asset configuration for the current user.
	 *
	 * @return the configuration
	 */
	// @formatter:off
	@Operation(operationId = "oscpAssetView",
			summary = "View an asset",
			description = """
					View an asset.
					""" + OscpApiDocs.UNKNOWN_ASSET_NOTE,
			externalDocs = @ExternalDocumentation(description = "Assets view",
					url = UserApiDocs.OSCP_API_URL + "#assets-view"))
	@ApiResponse(responseCode = "200", description = "The asset.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "asset", summary = "A charger",
					value = OscpApiExamples.ASSET)))
	// @formatter:on
	@RequestMapping(method = GET, value = "/assets/{assetId}")
	public Result<AssetConfiguration> getAsset(@Parameter(description = "The ID of the asset to view.",
			example = "1") @PathVariable Long assetId) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		AssetConfiguration result = userOscpBiz().assetForUser(userId, assetId);
		return success(result);
	}

	/**
	 * Update an asset configuration for the current user.
	 *
	 * @return the configuration
	 */
	// @formatter:off
	@Operation(operationId = "oscpAssetUpdate",
			summary = "Update an asset",
			description = """
					Replace an asset with the complete one given.
					""" + OscpApiDocs.NODE_NOTE + "\n\n"
					+ OscpApiDocs.UNKNOWN_ASSET_NOTE,
			externalDocs = @ExternalDocumentation(description = "Assets update",
					url = UserApiDocs.OSCP_API_URL + "#assets-update"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "asset", summary = "A charger",
							value = OscpApiExamples.ASSET_INPUT)))
	@ApiResponse(responseCode = "200", description = "The saved asset.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "asset", summary = "A charger",
					value = OscpApiExamples.ASSET)))
	// @formatter:on
	@RequestMapping(method = PUT, value = "/assets/{assetId}", consumes = APPLICATION_JSON_VALUE)
	public Result<AssetConfiguration> updateAsset(
			@Parameter(description = "The ID of the asset to update.",
					example = "1") @PathVariable Long assetId,
			@Valid @RequestBody AssetConfigurationInput input) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		AssetConfiguration result = userOscpBiz().updateAsset(userId, assetId, input);
		return success(result);
	}

	/**
	 * Delete an asset configuration for the current user.
	 *
	 * @return the configuration
	 */
	// @formatter:off
	@Operation(operationId = "oscpAssetDelete",
			summary = "Delete an asset",
			description = """
					Delete an asset. Its datum are kept.
					""" + OscpApiDocs.DELETE_UNKNOWN_NOTE,
			externalDocs = @ExternalDocumentation(description = "Assets delete",
					url = UserApiDocs.OSCP_API_URL + "#assets-delete"))
	@ApiResponse(responseCode = "200", description = "The asset was deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(method = DELETE, value = "/assets/{assetId}")
	public Result<Void> deleteAsset(@Parameter(description = "The ID of the asset to delete.",
			example = "1") @PathVariable Long assetId) {
		final Long userId = SecurityUtils.getCurrentActorUserId();
		userOscpBiz().deleteAsset(userId, assetId);
		return success();
	}

}
