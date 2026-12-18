/* ==================================================================
 * UserFluxSettingsController.java - 25/06/2024 5:25:39 pm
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

import static net.solarnetwork.central.datum.v2.support.DatumUtils.criteriaFromFilter;
import static net.solarnetwork.central.security.AuthorizationException.requireNonNullObject;
import static net.solarnetwork.central.security.SecurityUtils.getCurrentActorUserId;
import static net.solarnetwork.central.web.WebUtils.uriWithoutHost;
import static net.solarnetwork.domain.Result.success;
import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.fromMethodCall;
import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;
import java.net.URI;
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
import io.swagger.v3.oas.annotations.enums.Explode;
import io.swagger.v3.oas.annotations.enums.ParameterStyle;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import net.solarnetwork.central.datum.domain.DatumFilterCommand;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;
import net.solarnetwork.central.reg.web.domain.flux.FluxAggregatePublishSettingsFindParameters;
import net.solarnetwork.central.reg.web.domain.flux.FluxApiExamples;
import net.solarnetwork.central.user.datum.flux.biz.UserFluxBiz;
import net.solarnetwork.central.user.datum.flux.dao.BasicFluxConfigurationFilter;
import net.solarnetwork.central.user.datum.flux.domain.UserFluxAggregatePublishConfiguration;
import net.solarnetwork.central.user.datum.flux.domain.UserFluxAggregatePublishConfigurationInput;
import net.solarnetwork.central.user.datum.flux.domain.UserFluxDefaultAggregatePublishConfiguration;
import net.solarnetwork.central.user.datum.flux.domain.UserFluxDefaultAggregatePublishConfigurationInput;
import net.solarnetwork.central.web.GlobalExceptionRestController;
import net.solarnetwork.central.web.domain.ApiDocs;
import net.solarnetwork.central.web.domain.ApiExamples;
import net.solarnetwork.central.web.domain.ResultResponse;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.domain.Result;
import net.solarnetwork.util.ObjectUtils;

/**
 * Web service API for SolarFlux settings management.
 *
 * @author matt
 * @version 1.1
 */
@GlobalExceptionRestController
@RestController("v1FluxSettingsController")
@RequestMapping(value = { "/api/v1/sec/user/flux", "/u/sec/flux" })
// @formatter:off
@Tag(name = "solarflux", description = """
		Methods to manage how SolarNetwork publishes aggregate datum to SolarFlux. They do not
		manage how nodes publish to SolarFlux: that is set on each node.

		For each datum stream of the account's nodes, SolarNetwork uses the matching settings with
		the highest ID, preferring settings that list both node and source IDs to settings that
		apply to all nodes or all sources. With no matching settings it uses the default settings,
		and with no default settings it does not publish.""",
		externalDocs = @ExternalDocumentation(description = "SolarFlux guide",
				url = ApiDocs.WIKI_URL + "SolarFlux-API"))
// @formatter:on
public class UserFluxSettingsController {

	private final UserFluxBiz userFluxBiz;

	/**
	 * Constructor.
	 *
	 * @param userFluxBiz
	 *        the user SolarFlux service to use
	 */
	public UserFluxSettingsController(UserFluxBiz userFluxBiz) {
		super();
		this.userFluxBiz = ObjectUtils.requireNonNullArgument(userFluxBiz, "userFluxBiz");
	}

	/**
	 * Get the default aggregate publish settings for the current actor.
	 *
	 * @return the settings
	 */
	// @formatter:off
	@Operation(operationId = "fluxDefaultSettingsView",
			summary = "View the default aggregate datum publish settings",
			description = """
					View the default SolarFlux aggregate datum publish settings of the account. When
					none have been saved, the response has `publish` and `retain` set to `false` and
					`created` set to `1970-01-01 00:00:00Z`.""",
			externalDocs = @ExternalDocumentation(
					description = "Aggregate datum publish default settings view",
					url = UserApiDocs.FLUX_API_URL + "#aggregate-datum-publish-default-settings-view"))
	@ApiResponse(responseCode = "200", description = "The default settings.",
			useReturnTypeSchema = true,
			content = @Content(examples = {
					@ExampleObject(name = "settings", summary = "Saved settings",
							value = FluxApiExamples.DEFAULT_SETTINGS),
					@ExampleObject(name = "none", summary = "No saved settings",
							value = FluxApiExamples.DEFAULT_SETTINGS_NONE) }))
	// @formatter:on
	@RequestMapping(value = "/agg/pub/default-settings", method = RequestMethod.GET)
	public Result<UserFluxDefaultAggregatePublishConfiguration> viewDefaultAggregatePublishConfiguration() {
		var result = userFluxBiz.defaultAggregatePublishConfigurationForUser(getCurrentActorUserId());
		return success(result);
	}

	/**
	 * Save the default aggregate publish settings for the current user.
	 *
	 * @param input
	 *        the settings to save
	 * @return the persisted settings
	 */
	// @formatter:off
	@Operation(operationId = "fluxDefaultSettingsSave",
			summary = "Save the default aggregate datum publish settings",
			description = "Save the default SolarFlux aggregate datum publish settings of the account.",
			externalDocs = @ExternalDocumentation(
					description = "Aggregate datum publish default settings save",
					url = UserApiDocs.FLUX_API_URL + "#aggregate-datum-publish-default-settings-save"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "settings", summary = "Publish without retain",
							value = FluxApiExamples.DEFAULT_SETTINGS_INPUT)))
	@ApiResponse(responseCode = "200", description = "The saved settings.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "settings", summary = "Settings",
					value = FluxApiExamples.DEFAULT_SETTINGS)))
	// @formatter:on
	@RequestMapping(value = "/agg/pub/default-settings", method = RequestMethod.PUT)
	public Result<UserFluxDefaultAggregatePublishConfiguration> updateDefaultAggregatePublishConfiguration(
			@Valid @RequestBody UserFluxDefaultAggregatePublishConfigurationInput input) {
		var result = userFluxBiz.saveDefaultAggregatePublishConfiguration(getCurrentActorUserId(),
				input);
		return success(result);
	}

	/**
	 * Save the default aggregate publish settings for the current user.
	 *
	 * @return an empty result
	 */
	// @formatter:off
	@Operation(operationId = "fluxDefaultSettingsDelete",
			summary = "Delete the default aggregate datum publish settings",
			description = """
					Delete the default SolarFlux aggregate datum publish settings of the account. Datum
					streams that no other settings match are then not published.""",
			externalDocs = @ExternalDocumentation(
					description = "Aggregate datum publish default settings delete",
					url = UserApiDocs.FLUX_API_URL + "#aggregate-datum-publish-default-settings-delete"))
	@ApiResponse(responseCode = "200", description = "The settings were deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(value = "/agg/pub/default-settings", method = RequestMethod.DELETE)
	public Result<Void> deleteDefaultAggregatePublishConfiguration() {
		userFluxBiz.deleteDefaultAggregatePublishConfiguration(getCurrentActorUserId());
		return success();
	}

	/**
	 * List aggregate publish settings for the current user.
	 *
	 * @param filter
	 *        the filter
	 * @return the matching settings
	 */
	// @formatter:off
	@Operation(operationId = "fluxSettingsList",
			summary = "List aggregate datum publish settings",
			description = """
					List the SolarFlux aggregate datum publish settings of the account that match
					optional search criteria, sorted by ID. When both node and source criteria are
					given, settings must match both.""",
			externalDocs = @ExternalDocumentation(description = "Aggregate datum publish settings list",
					url = UserApiDocs.FLUX_API_URL + "#aggregate-datum-publish-settings-list"),
			parameters = {
					@Parameter(name = "filter", description = "The search criteria.",
							schema = @Schema(implementation = FluxAggregatePublishSettingsFindParameters.class),
							style = ParameterStyle.FORM, explode = Explode.TRUE) })
	@ApiResponse(responseCode = "200", description = "The matching settings.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "list",
					summary = "Settings that include node 1", value = FluxApiExamples.SETTINGS_LIST)))
	// @formatter:on
	@RequestMapping(value = "/agg/pub/settings", method = RequestMethod.GET)
	public Result<FilterResults<UserFluxAggregatePublishConfiguration, UserLongCompositePK>> listAggregatePublishConfigurations(
			DatumFilterCommand filter) {
		var f = new BasicFluxConfigurationFilter();
		f.copyFrom(criteriaFromFilter(filter));
		var result = userFluxBiz.aggregatePublishConfigurationsForUser(getCurrentActorUserId(), f);
		return success(result);
	}

	/**
	 * Create a new aggregate publish settings for the current user.
	 *
	 * @param input
	 *        the settings to create
	 * @return the persisted settings
	 */
	// @formatter:off
	@Operation(operationId = "fluxSettingsCreate",
			summary = "Create aggregate datum publish settings",
			description = "Create SolarFlux aggregate datum publish settings for some nodes and sources.",
			externalDocs = @ExternalDocumentation(
					description = "Aggregate datum publish settings create",
					url = UserApiDocs.FLUX_API_URL + "#aggregate-datum-publish-settings-create"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "settings", summary = "Two meters of two nodes",
							value = FluxApiExamples.SETTINGS_INPUT)))
	@ApiResponse(responseCode = "201", description = "The created settings, with their ID.",
			useReturnTypeSchema = true,
			headers = @Header(name = "Location", description = "The path of the created settings.",
					schema = @Schema(type = "string",
							example = "/solaruser/api/v1/sec/user/flux/agg/pub/settings/1")),
			content = @Content(examples = @ExampleObject(name = "settings", summary = "Settings",
					value = FluxApiExamples.SETTINGS)))
	// @formatter:on
	@RequestMapping(value = "/agg/pub/settings", method = RequestMethod.POST)
	public ResponseEntity<Result<UserFluxAggregatePublishConfiguration>> createAggregatePublishConfiguration(
			@Valid @RequestBody UserFluxAggregatePublishConfigurationInput input) {
		UserLongCompositePK id = UserLongCompositePK.unassignedEntityIdKey(getCurrentActorUserId());
		UserFluxAggregatePublishConfiguration result = userFluxBiz.saveAggregatePublishConfiguration(id,
				input);
		URI loc = uriWithoutHost(fromMethodCall(on(UserFluxSettingsController.class)
				.viewAggregatePublishConfiguration(result.getConfigurationId())));
		return ResponseEntity.created(loc).body(success(result));
	}

	/**
	 * Get aggregate publish settings for the current actor.
	 *
	 * @param configurationId
	 *        the ID of the configuration to get
	 * @return the settings
	 */
	// @formatter:off
	@Operation(operationId = "fluxSettingsView",
			summary = "View aggregate datum publish settings",
			description = """
					View SolarFlux aggregate datum publish settings. Settings that do not exist, or
					belong to another account, get a `403` response.""",
			externalDocs = @ExternalDocumentation(description = "Aggregate datum publish settings view",
					url = UserApiDocs.FLUX_API_URL + "#aggregate-datum-publish-settings-view"))
	@ApiResponse(responseCode = "200", description = "The settings.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "settings", summary = "Settings",
					value = FluxApiExamples.SETTINGS)))
	// @formatter:on
	@RequestMapping(value = "/agg/pub/settings/{configurationId}", method = RequestMethod.GET)
	public Result<UserFluxAggregatePublishConfiguration> viewAggregatePublishConfiguration(
			@Parameter(description = "The ID of the settings to view.",
					example = "1") @PathVariable Long configurationId) {
		var result = userFluxBiz.aggregatePublishConfigurationForUser(getCurrentActorUserId(),
				configurationId);
		return success(requireNonNullObject(result, configurationId));
	}

	/**
	 * Update aggregate publish settings for the current actor.
	 *
	 * @param configurationId
	 *        the ID of the configuration to get
	 * @param input
	 *        the settings to save
	 * @return the persisted settings
	 */
	// @formatter:off
	@Operation(operationId = "fluxSettingsUpdate",
			summary = "Update aggregate datum publish settings",
			description = """
					Replace SolarFlux aggregate datum publish settings with the complete settings
					given. Settings that do not exist, or belong to another account, get a `403`
					response.""",
			externalDocs = @ExternalDocumentation(
					description = "Aggregate datum publish settings update",
					url = UserApiDocs.FLUX_API_URL + "#aggregate-datum-publish-settings-update"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "settings", summary = "Two meters of two nodes",
							value = FluxApiExamples.SETTINGS_INPUT)))
	@ApiResponse(responseCode = "200", description = "The saved settings.", useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "settings", summary = "Settings",
					value = FluxApiExamples.SETTINGS)))
	// @formatter:on
	@RequestMapping(value = "/agg/pub/settings/{configurationId}", method = RequestMethod.PUT)
	public Result<UserFluxAggregatePublishConfiguration> updateAggregatePublishConfiguration(
			@Parameter(description = "The ID of the settings to update.",
					example = "1") @PathVariable Long configurationId,
			@Valid @RequestBody UserFluxAggregatePublishConfigurationInput input) {
		var id = new UserLongCompositePK(getCurrentActorUserId(), configurationId);
		var result = userFluxBiz.saveAggregatePublishConfiguration(id, input);
		return success(result);
	}

	/**
	 * Delete aggregate publish settings for the current actor.
	 *
	 * @param configurationId
	 *        the ID of the configuration to delete
	 * @return an empty result
	 */
	// @formatter:off
	@Operation(operationId = "fluxSettingsDelete",
			summary = "Delete aggregate datum publish settings",
			description = """
					Delete SolarFlux aggregate datum publish settings. Settings that do not exist are
					ignored.""",
			externalDocs = @ExternalDocumentation(
					description = "Aggregate datum publish settings delete",
					url = UserApiDocs.FLUX_API_URL + "#aggregate-datum-publish-settings-delete"))
	@ApiResponse(responseCode = "200", description = "The settings were deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(value = "/agg/pub/settings/{configurationId}", method = RequestMethod.DELETE)
	public Result<UserFluxAggregatePublishConfiguration> deleteAggregatePublishConfiguration(
			@Parameter(description = "The ID of the settings to delete.",
					example = "1") @PathVariable Long configurationId) {
		var id = new UserLongCompositePK(getCurrentActorUserId(), configurationId);
		userFluxBiz.deleteAggregatePublishConfiguration(id);
		return success();
	}

}
