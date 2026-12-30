/* ==================================================================
 * UserCloudIntegrationsControlsController.java - 12/11/2025 11:46:24 am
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
import static net.solarnetwork.central.web.WebUtils.uriWithoutHost;
import static net.solarnetwork.domain.Result.success;
import static net.solarnetwork.service.LocalizedServiceInfoProvider.localizedServiceSettings;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.fromMethodCall;
import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;
import java.net.URI;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Locale;
import org.springframework.context.annotation.Profile;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.WebRequest;
import io.swagger.v3.oas.annotations.ExternalDocumentation;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.Explode;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.enums.ParameterStyle;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import net.solarnetwork.central.c2c.biz.CloudControlService;
import net.solarnetwork.central.c2c.biz.CloudIntegrationService;
import net.solarnetwork.central.c2c.config.SolarNetCloudIntegrationsConfiguration;
import net.solarnetwork.central.c2c.dao.BasicFilter;
import net.solarnetwork.central.c2c.domain.CloudControlConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDataValue;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;
import net.solarnetwork.central.reg.web.domain.c2c.CloudControlFindParameters;
import net.solarnetwork.central.reg.web.domain.c2c.CloudControlServiceInfoListResultResponse;
import net.solarnetwork.central.reg.web.domain.c2c.CloudIntegrationApiDocs;
import net.solarnetwork.central.reg.web.domain.c2c.CloudIntegrationApiExamples;
import net.solarnetwork.central.user.c2c.biz.UserCloudIntegrationsBiz;
import net.solarnetwork.central.user.c2c.domain.CloudControlConfigurationInput;
import net.solarnetwork.central.web.GlobalExceptionRestController;
import net.solarnetwork.central.web.domain.ApiExamples;
import net.solarnetwork.central.web.domain.ResultResponse;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.domain.LocalizedServiceInfo;
import net.solarnetwork.domain.Result;

/**
 * Web service API for cloud integrations controls management.
 *
 * @author matt
 * @version 1.1
 */
@Profile(SolarNetCloudIntegrationsConfiguration.CLOUD_INTEGRATIONS)
@GlobalExceptionRestController
@RestController("v1CloudIntegrationsControlsController")
@RequestMapping(value = { "/api/v1/sec/user/c2c", "/u/sec/c2c" })
public class UserCloudIntegrationsControlsController {

	private final UserCloudIntegrationsBiz biz;

	/**
	 * Constructor.
	 *
	 * @param userCloudIntegrationsBiz
	 *        the user cloud integrations service
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public UserCloudIntegrationsControlsController(UserCloudIntegrationsBiz userCloudIntegrationsBiz) {
		super();
		this.biz = requireNonNullArgument(userCloudIntegrationsBiz, "userCloudIntegrationsBiz");
	}

	/**
	 * List the available control services for a given integration service.
	 *
	 * @param identifier
	 *        the service identifier
	 * @param locale
	 *        the desired locale
	 * @return the services
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.CONTROL_TAG,
			description = CloudIntegrationApiDocs.CONTROL_TAG_DESCRIPTION,
			externalDocs = @ExternalDocumentation(description = "Cloud integrations guide",
					url = UserApiDocs.CLOUD_INTEGRATIONS_GUIDE_URL))
	@Operation(operationId = "cloudControlServiceList",
			summary = "List control services",
			description = """
					List the ways to control the devices of a cloud service, with the settings of each.
					The list is empty for a cloud service without support for controls.
					""" + CloudIntegrationApiDocs.UNKNOWN_SERVICE_NOTE + "\n\n"
							+ CloudIntegrationApiDocs.LOCALE_NOTE,
			externalDocs = @ExternalDocumentation(description = "Cloud integrations guide",
					url = UserApiDocs.CLOUD_INTEGRATIONS_GUIDE_URL))
	@ApiResponse(responseCode = "200", description = "The control services.", content = {
			@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					schema = @Schema(implementation = CloudControlServiceInfoListResultResponse.class),
					examples = @ExampleObject(name = "list", summary = "The control services",
							value = CloudIntegrationApiExamples.CONTROL_SERVICES)),
			@Content(mediaType = MediaType.APPLICATION_CBOR_VALUE,
					schema = @Schema(implementation = CloudControlServiceInfoListResultResponse.class)) })
	// @formatter:on
	@RequestMapping(value = "/services/controls", method = RequestMethod.GET)
	public Result<Iterable<LocalizedServiceInfo>> availableCloudControlServicesForIntegration(@Parameter(
			description = "The `id` of the cloud integration service to list the control services of.",
			example = "s10k.c2c.i9n.example") @RequestParam("identifier") String identifier,
			Locale locale) {
		final CloudIntegrationService service = biz.integrationService(identifier);
		if ( service == null ) {
			return success();
		}
		final var services = service.controlServices();
		var result = localizedServiceSettings(services, locale);
		return success(result);
	}

	/**
	 * List the available control data filters for a given control service.
	 *
	 * @param identifier
	 *        the service identifier
	 * @param locale
	 *        the desired locale
	 * @return the filters
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.CONTROL_TAG)
	@Operation(operationId = "cloudControlDataFilterList",
			summary = "List data filters of a control service",
			description = """
					List the filters to find the data values of a control service with. The `id` of each
					is the name of a query parameter of the list control data values method.
					""" + CloudIntegrationApiDocs.UNKNOWN_SERVICE_NOTE + "\n\n"
							+ CloudIntegrationApiDocs.LOCALE_NOTE,
			externalDocs = @ExternalDocumentation(description = "Cloud integrations guide",
					url = UserApiDocs.CLOUD_INTEGRATIONS_GUIDE_URL))
	@ApiResponse(responseCode = "200", description = "The data filters.",
			useReturnTypeSchema = true,
			content = @Content(
					examples = @ExampleObject(name = "list", summary = "The filters of a service",
							value = CloudIntegrationApiExamples.CONTROL_FILTERS)))
	// @formatter:on
	@RequestMapping(value = "/services/controls/data-filters", method = RequestMethod.GET)
	public Result<Iterable<LocalizedServiceInfo>> availableCloudControlFilters(
			@Parameter(description = "The `id` of the control service to list the filters of.",
					example = "s10k.c2c.ctrl.example") @RequestParam("identifier") String identifier,
			Locale locale) {
		final CloudControlService service = biz.controlService(identifier);
		if ( service == null ) {
			return success();
		}
		final var result = service.dataValueFilters(locale);
		return success(result);
	}

	/*-=======================
	 * Control Data Values
	 *-======================= */

	/**
	 * List the data values for a control service and an optional filter.
	 *
	 * @param integrationId
	 *        the ID of the cloud integration
	 * @param controlServiceIdentifier
	 *        the service identifier of the {@link CloudControlService} to use,
	 *        or {@code null} for the first one available
	 * @param req
	 *        the HTTP request to obtain filter parameters from
	 * @return the values
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.CONTROL_TAG)
	@Operation(operationId = "cloudIntegrationControlDataValueList",
			summary = "List data values for controls",
			description = """
					List the devices of a cloud service that can be controlled, to use in cloud controls.

					""" + CloudIntegrationApiDocs.DATA_VALUES_DESCRIPTION + """


					Each control service has its own filters: the list data filters method gives their
					names. The parameters here are the ones of all services together.

					""" + CloudIntegrationApiDocs.UNKNOWN_INTEGRATION_NOTE + """

					So does one whose service has no support for controls.""",
			externalDocs = @ExternalDocumentation(description = "Cloud integrations guide",
					url = UserApiDocs.CLOUD_INTEGRATIONS_GUIDE_URL),
			parameters = {
					@Parameter(name = "systemId", in = ParameterIn.QUERY,
							description = "A system identifier.",
							schema = @Schema(type = "string")),
					@Parameter(name = "deviceId", in = ParameterIn.QUERY,
							description = "A device identifier.",
							schema = @Schema(type = "string")) })
	@ApiResponse(responseCode = "200", description = "The data values.",
			useReturnTypeSchema = true,
			content = @Content(
					examples = @ExampleObject(name = "controls", summary = "The controls of a device",
							value = CloudIntegrationApiExamples.CONTROL_DATA_VALUES)))
	// @formatter:on
	@RequestMapping(value = "/integrations/{integrationId}/control-data-values",
			method = RequestMethod.GET)
	public Result<Iterable<CloudDataValue>> listCloudControlDataValues(
			@Parameter(description = "The ID of the cloud integration.",
					example = "1") @PathVariable Long integrationId,
			@Parameter(description = """
					The `id` of the control service to use, if the cloud service has more than one. The
					first one is used if this is left out.""",
					example = "s10k.c2c.ctrl.example") @RequestParam(value = "controlServiceIdentifier",
							required = false) String controlServiceIdentifier,
			@Parameter(hidden = true) WebRequest req) {
		var filter = new LinkedHashMap<String, Object>(4);
		for ( Iterator<String> itr = req.getParameterNames(); itr.hasNext(); ) {
			String param = itr.next();
			if ( "controlServiceIdentifier".equals(param) ) {
				continue;
			}
			Object val = req.getParameter(param);
			if ( val != null ) {
				filter.put(param, val);
			}
		}
		var result = biz.listControlDataValues(
				new UserLongCompositePK(getCurrentActorUserId(), integrationId),
				controlServiceIdentifier, filter);
		return success(result);
	}

	/*-=======================
	 * Controls
	 *-======================= */

	/**
	 * List cloud controls.
	 *
	 * @param filter
	 *        the search criteria
	 * @return the matching cloud controls
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.CONTROL_TAG)
	@Operation(operationId = "cloudControlList",
			summary = "List cloud controls",
			description = """
					List the cloud controls of the account that match optional search criteria, sorted by
					ID. If the security policy of the token is limited to some nodes, only the controls
					of those are listed.""",
			externalDocs = @ExternalDocumentation(description = "Cloud integrations guide",
					url = UserApiDocs.CLOUD_INTEGRATIONS_GUIDE_URL),
			parameters = {
					@Parameter(name = "filter", description = "The search criteria.",
							schema = @Schema(implementation = CloudControlFindParameters.class),
							style = ParameterStyle.FORM, explode = Explode.TRUE) })
	@ApiResponse(responseCode = "200", description = "The matching cloud controls.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "list", summary = "One cloud control",
							value = CloudIntegrationApiExamples.CONTROL_LIST)))
	// @formatter:on
	@RequestMapping(value = "/controls", method = RequestMethod.GET)
	public Result<FilterResults<CloudControlConfiguration, UserLongCompositePK>> listCloudControlConfigurations(
			BasicFilter filter) {
		var result = biz.listConfigurationsForUser(getCurrentActorUserId(), filter,
				CloudControlConfiguration.class);
		return success(result);
	}

	/**
	 * Create a cloud control.
	 *
	 * @param input
	 *        the cloud control to save
	 * @return the created cloud control
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.CONTROL_TAG)
	@Operation(operationId = "cloudControlCreate",
			summary = "Create a cloud control",
			description = """
					Create a cloud control. The service and its settings are not checked.
					A cloud integration that the account does not have
					""" + CloudIntegrationApiDocs.UNKNOWN_REFERENCE_NOTE + """

					A node of another account, or that the security policy of the token does not allow,
					gets a `403` response.""",
			externalDocs = @ExternalDocumentation(description = "Cloud integrations guide",
					url = UserApiDocs.CLOUD_INTEGRATIONS_GUIDE_URL))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "control", summary = "A power limit",
							value = CloudIntegrationApiExamples.CONTROL_INPUT)))
	@ApiResponse(responseCode = "201", description = "The created cloud control, with its ID.",
			useReturnTypeSchema = true,
			headers = @Header(name = "Location", description = "The path of the created cloud control.",
					schema = @Schema(type = "string",
							example = "/solaruser/api/v1/sec/user/c2c/controls/1")),
			content = @Content(examples = @ExampleObject(name = "control", summary = "A cloud control",
							value = CloudIntegrationApiExamples.CONTROL)))
	// @formatter:on
	@RequestMapping(value = "/controls", method = RequestMethod.POST)
	public ResponseEntity<Result<CloudControlConfiguration>> createCloudControlConfiguration(
			@Valid @RequestBody CloudControlConfigurationInput input) {
		var id = UserLongCompositePK.unassignedEntityIdKey(getCurrentActorUserId());
		var result = biz.saveConfiguration(id, input);
		URI loc = uriWithoutHost(fromMethodCall(on(UserCloudIntegrationsControlsController.class)
				.getCloudControlConfiguration(result.getConfigId())));
		return ResponseEntity.created(loc).body(success(result));
	}

	/**
	 * Get a cloud control.
	 *
	 * @param cloudControlId
	 *        the ID of the cloud control
	 * @return the cloud control
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.CONTROL_TAG)
	@Operation(operationId = "cloudControlView",
			summary = "View a cloud control",
			description = """
					View a cloud control.
					""" + CloudIntegrationApiDocs.UNKNOWN_CONTROL_NOTE,
			externalDocs = @ExternalDocumentation(description = "Cloud integrations guide",
					url = UserApiDocs.CLOUD_INTEGRATIONS_GUIDE_URL))
	@ApiResponse(responseCode = "200", description = "The cloud control.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "control", summary = "A cloud control",
							value = CloudIntegrationApiExamples.CONTROL)))
	// @formatter:on
	@RequestMapping(value = "/controls/{cloudControlId}", method = RequestMethod.GET)
	public Result<CloudControlConfiguration> getCloudControlConfiguration(
			@Parameter(description = "The ID of the cloud control to view.",
					example = "1") @PathVariable Long cloudControlId) {
		var id = new UserLongCompositePK(getCurrentActorUserId(), cloudControlId);
		return success(biz.configurationForId(id, CloudControlConfiguration.class));
	}

	/**
	 * Update a cloud control.
	 *
	 * @param cloudControlId
	 *        the ID of the cloud control
	 * @param input
	 *        the cloud control to save
	 * @return the saved cloud control
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.CONTROL_TAG)
	@Operation(operationId = "cloudControlUpdate",
			summary = "Update a cloud control",
			description = """
					Replace a cloud control with the complete one given, with all of its settings.
					""" + CloudIntegrationApiDocs.UPDATE_NOTE + "\n"
							+ CloudIntegrationApiDocs.UNKNOWN_CONTROL_NOTE + """

					A cloud integration that the account does not have
					""" + CloudIntegrationApiDocs.UNKNOWN_REFERENCE_NOTE,
			externalDocs = @ExternalDocumentation(description = "Cloud integrations guide",
					url = UserApiDocs.CLOUD_INTEGRATIONS_GUIDE_URL))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "control", summary = "A power limit",
							value = CloudIntegrationApiExamples.CONTROL_INPUT)))
	@ApiResponse(responseCode = "200", description = "The saved cloud control.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "control", summary = "A cloud control",
							value = CloudIntegrationApiExamples.CONTROL)))
	// @formatter:on
	@RequestMapping(value = "/controls/{cloudControlId}", method = RequestMethod.PUT)
	public Result<CloudControlConfiguration> updateCloudControlConfiguration(
			@Parameter(description = "The ID of the cloud control to update.",
					example = "1") @PathVariable Long cloudControlId,
			@Valid @RequestBody CloudControlConfigurationInput input) {
		var id = new UserLongCompositePK(getCurrentActorUserId(), cloudControlId);
		return success(biz.saveConfiguration(id, input));
	}

	/**
	 * Update the enabled status of a cloud control.
	 *
	 * @param cloudControlId
	 *        the ID of the cloud control
	 * @param enabled
	 *        the enabled status to set
	 * @return an empty result
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.CONTROL_TAG)
	@Operation(operationId = "cloudControlEnable",
			summary = "Enable or disable a cloud control",
			description = """
					Enable or disable a cloud control. A disabled control does not get instructions:
					they are given to the node instead, as if there were no cloud control. The same
					goes for the controls of a disabled cloud integration.
					""" + CloudIntegrationApiDocs.UNKNOWN_CONTROL_NOTE,
			externalDocs = @ExternalDocumentation(description = "Cloud integrations guide",
					url = UserApiDocs.CLOUD_INTEGRATIONS_GUIDE_URL))
	@ApiResponse(responseCode = "200", description = "The cloud control was updated.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(value = "/controls/{cloudControlId}/enabled/{enabled}", method = RequestMethod.POST)
	public Result<Void> enableCloudControlConfiguration(
			@Parameter(description = "The ID of the cloud control to update.",
					example = "1") @PathVariable Long cloudControlId,
			@Parameter(description = "`true` to enable, or `false` to disable.",
					example = "true") @PathVariable boolean enabled) {
		var id = new UserLongCompositePK(getCurrentActorUserId(), cloudControlId);
		biz.updateConfigurationEnabled(id, enabled, CloudControlConfiguration.class);
		return success();
	}

	/**
	 * Delete a cloud control.
	 *
	 * @param cloudControlId
	 *        the ID of the cloud control
	 * @return an empty result
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.CONTROL_TAG)
	@Operation(operationId = "cloudControlDelete",
			summary = "Delete a cloud control",
			description = """
					Delete a cloud control. A cloud control that does not exist is ignored.""",
			externalDocs = @ExternalDocumentation(description = "Cloud integrations guide",
					url = UserApiDocs.CLOUD_INTEGRATIONS_GUIDE_URL))
	@ApiResponse(responseCode = "200", description = "The cloud control was deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(value = "/controls/{cloudControlId}", method = RequestMethod.DELETE)
	public Result<Void> deleteCloudControlConfiguration(
			@Parameter(description = "The ID of the cloud control to delete.",
					example = "1") @PathVariable Long cloudControlId) {
		var id = new UserLongCompositePK(getCurrentActorUserId(), cloudControlId);
		biz.deleteConfiguration(id, CloudControlConfiguration.class);
		return success();
	}

}
