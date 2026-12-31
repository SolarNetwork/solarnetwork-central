/* ==================================================================
 * UserCloudIntegrationsController.java - 30/09/2024 11:46:24 am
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
import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.fromMethodCall;
import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;
import java.net.URI;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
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
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import net.solarnetwork.central.c2c.biz.CloudDatumStreamService;
import net.solarnetwork.central.c2c.biz.CloudIntegrationService;
import net.solarnetwork.central.c2c.config.SolarNetCloudIntegrationsConfiguration;
import net.solarnetwork.central.c2c.dao.BasicFilter;
import net.solarnetwork.central.c2c.domain.BasicQueryFilter;
import net.solarnetwork.central.c2c.domain.CloudDataValue;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamMappingConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamPollTaskEntity;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamPropertyConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamQueryResult;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamRakeTaskEntity;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamSettings;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamSettingsEntity;
import net.solarnetwork.central.c2c.domain.CloudIntegrationConfiguration;
import net.solarnetwork.central.c2c.domain.UserSettingsEntity;
import net.solarnetwork.central.dao.ModifiableServicePropertiesDao.MergeMode;
import net.solarnetwork.central.domain.BasicClaimableJobState;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.domain.UserLongIntegerCompositePK;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;
import net.solarnetwork.central.reg.web.domain.c2c.CloudDatumFindParameters;
import net.solarnetwork.central.reg.web.domain.c2c.CloudDatumStreamFindParameters;
import net.solarnetwork.central.reg.web.domain.c2c.CloudDatumStreamMappingFindParameters;
import net.solarnetwork.central.reg.web.domain.c2c.CloudDatumStreamPollTaskFindParameters;
import net.solarnetwork.central.reg.web.domain.c2c.CloudDatumStreamPropertyFindParameters;
import net.solarnetwork.central.reg.web.domain.c2c.CloudDatumStreamRakeTaskFindParameters;
import net.solarnetwork.central.reg.web.domain.c2c.CloudDatumStreamServiceInfoListResultResponse;
import net.solarnetwork.central.reg.web.domain.c2c.CloudDatumStreamSettingsFindParameters;
import net.solarnetwork.central.reg.web.domain.c2c.CloudIntegrationApiDocs;
import net.solarnetwork.central.reg.web.domain.c2c.CloudIntegrationApiExamples;
import net.solarnetwork.central.reg.web.domain.c2c.CloudIntegrationFindParameters;
import net.solarnetwork.central.reg.web.domain.c2c.CloudIntegrationServiceInfoListResultResponse;
import net.solarnetwork.central.reg.web.domain.c2c.CloudServicePropertiesResultResponse;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.user.c2c.biz.UserCloudIntegrationsBiz;
import net.solarnetwork.central.user.c2c.domain.CloudDatumStreamConfigurationInput;
import net.solarnetwork.central.user.c2c.domain.CloudDatumStreamMappingConfigurationInput;
import net.solarnetwork.central.user.c2c.domain.CloudDatumStreamPollTaskEntityInput;
import net.solarnetwork.central.user.c2c.domain.CloudDatumStreamPollTaskStateInput;
import net.solarnetwork.central.user.c2c.domain.CloudDatumStreamPropertyConfigurationInput;
import net.solarnetwork.central.user.c2c.domain.CloudDatumStreamRakeTaskEntityBaseInput;
import net.solarnetwork.central.user.c2c.domain.CloudDatumStreamRakeTaskEntityInput;
import net.solarnetwork.central.user.c2c.domain.CloudDatumStreamRakeTaskStateInput;
import net.solarnetwork.central.user.c2c.domain.CloudDatumStreamSettingsEntityInput;
import net.solarnetwork.central.user.c2c.domain.CloudIntegrationConfigurationInput;
import net.solarnetwork.central.user.c2c.domain.UserSettingsEntityInput;
import net.solarnetwork.central.web.GlobalExceptionRestController;
import net.solarnetwork.central.web.domain.ApiExamples;
import net.solarnetwork.central.web.domain.ResultResponse;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.domain.LocalizedServiceInfo;
import net.solarnetwork.domain.Result;
import net.solarnetwork.domain.datum.Datum;

/**
 * Web service API for cloud integrations management.
 *
 * @author matt
 * @version 1.11
 */
@Profile(SolarNetCloudIntegrationsConfiguration.CLOUD_INTEGRATIONS)
@GlobalExceptionRestController
@RestController("v1CloudIntegrationsController")
@RequestMapping(value = { "/api/v1/sec/user/c2c", "/u/sec/c2c" })
public class UserCloudIntegrationsController {

	private final UserCloudIntegrationsBiz userCloudIntegrationsBiz;

	/**
	 * Constructor.
	 *
	 * @param userCloudIntegrationsBiz
	 *        the user cloud integrations service
	 */
	public UserCloudIntegrationsController(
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
	 * List the available integration services.
	 *
	 * @param locale
	 *        the desired locale
	 * @return the services
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.INTEGRATION_TAG,
			description = CloudIntegrationApiDocs.INTEGRATION_TAG_DESCRIPTION,
			externalDocs = @ExternalDocumentation(description = "Cloud integrations guide",
					url = UserApiDocs.CLOUD_INTEGRATIONS_GUIDE_URL))
	@Operation(operationId = "cloudIntegrationServiceList",
			summary = "List cloud integration services",
			description = """
					List the cloud services that SolarNetwork supports, with the settings of each.
					""" + CloudIntegrationApiDocs.SERVICE_LINKS + "\n\n"
							+ CloudIntegrationApiDocs.LOCALE_NOTE,
			externalDocs = @ExternalDocumentation(description = "Integration Services list",
					url = UserApiDocs.CLOUD_INTEGRATIONS_API_URL + "#integration-services-list"))
	@ApiResponse(responseCode = "200", description = "The cloud integration services.", content = {
			@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					schema = @Schema(implementation = CloudIntegrationServiceInfoListResultResponse.class),
					examples = @ExampleObject(name = "list", summary = "The cloud integration services",
							value = CloudIntegrationApiExamples.INTEGRATION_SERVICES)),
			@Content(mediaType = MediaType.APPLICATION_CBOR_VALUE,
					schema = @Schema(implementation = CloudIntegrationServiceInfoListResultResponse.class)) })
	// @formatter:on
	@RequestMapping(value = "/services/integrations", method = RequestMethod.GET)
	public Result<Iterable<LocalizedServiceInfo>> availableCloudIntegrationServices(Locale locale) {
		final UserCloudIntegrationsBiz biz = biz();
		var services = biz.availableIntegrationServices();
		var result = localizedServiceSettings(services, locale);
		return success(result);
	}

	/**
	 * List the available datum stream services for a given integration service.
	 *
	 * @param identifier
	 *        the service identifier
	 * @param locale
	 *        the desired locale
	 * @return the services
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.DATUM_STREAM_TAG,
			description = CloudIntegrationApiDocs.DATUM_STREAM_TAG_DESCRIPTION,
			externalDocs = @ExternalDocumentation(description = "Cloud integrations guide",
					url = UserApiDocs.CLOUD_INTEGRATIONS_GUIDE_URL))
	@Operation(operationId = "cloudDatumStreamServiceList",
			summary = "List datum stream services",
			description = """
					List the ways to collect data from a cloud service, with the settings of each. The
					settings that many services have in common are described in the [cloud integrations
					guide](""" + UserApiDocs.CLOUD_INTEGRATIONS_GUIDE_URL + """
					#common-cloud-datum-stream-service-properties).
					""" + CloudIntegrationApiDocs.UNKNOWN_SERVICE_NOTE + "\n\n"
							+ CloudIntegrationApiDocs.LOCALE_NOTE,
			externalDocs = @ExternalDocumentation(description = "Datum Stream Services list",
					url = UserApiDocs.CLOUD_INTEGRATIONS_API_URL + "#datum-stream-services-list"))
	@ApiResponse(responseCode = "200", description = "The datum stream services.", content = {
			@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					schema = @Schema(implementation = CloudDatumStreamServiceInfoListResultResponse.class),
					examples = @ExampleObject(name = "list", summary = "The datum stream services",
							value = CloudIntegrationApiExamples.DATUM_STREAM_SERVICES)),
			@Content(mediaType = MediaType.APPLICATION_CBOR_VALUE,
					schema = @Schema(implementation = CloudDatumStreamServiceInfoListResultResponse.class)) })
	// @formatter:on
	@RequestMapping(value = "/services/datum-streams", method = RequestMethod.GET)
	public Result<Iterable<LocalizedServiceInfo>> availableCloudDatumStreamServicesForIntegration(
			@Parameter(
					description = "The `id` of the cloud integration service to list the datum stream services of.",
					example = "s10k.c2c.i9n.locus") @RequestParam("identifier") String identifier,
			Locale locale) {
		final UserCloudIntegrationsBiz biz = biz();
		final CloudIntegrationService service = biz.integrationService(identifier);
		if ( service == null ) {
			return success();
		}
		final var services = service.datumStreamServices();
		var result = localizedServiceSettings(services, locale);
		return success(result);
	}

	/**
	 * List the available datum stream data filters for a given datum stream
	 * service.
	 *
	 * @param identifier
	 *        the service identifier
	 * @param locale
	 *        the desired locale
	 * @return the filters
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.DATUM_STREAM_TAG)
	@Operation(operationId = "cloudDatumStreamDataFilterList",
			summary = "List data filters of a datum stream service",
			description = """
					List the filters to find the data values of a datum stream service with. The `id` of
					each is the name of a query parameter of the list data values method.
					""" + CloudIntegrationApiDocs.UNKNOWN_SERVICE_NOTE + "\n\n"
							+ CloudIntegrationApiDocs.LOCALE_NOTE,
			externalDocs = @ExternalDocumentation(description = "Datum Stream Data Filters list",
					url = UserApiDocs.CLOUD_INTEGRATIONS_API_URL + "#datum-stream-data-filters-list"))
	@ApiResponse(responseCode = "200", description = "The data filters.",
			useReturnTypeSchema = true,
			content = @Content(
					examples = @ExampleObject(name = "list", summary = "The filters of a service",
							value = CloudIntegrationApiExamples.DATUM_STREAM_FILTERS)))
	// @formatter:on
	@RequestMapping(value = "/services/datum-streams/data-filters", method = RequestMethod.GET)
	public Result<Iterable<LocalizedServiceInfo>> availableCloudDatumStreamFilters(
			@Parameter(description = "The `id` of the datum stream service to list the filters of.",
					example = "s10k.c2c.ds.locus") @RequestParam("identifier") String identifier,
			Locale locale) {
		final UserCloudIntegrationsBiz biz = biz();
		final CloudDatumStreamService service = biz.datumStreamService(identifier);
		if ( service == null ) {
			return success();
		}
		final var result = service.dataValueFilters(locale);
		return success(result);
	}

	/**
	 * List the available datum stream validations for a given datum stream
	 * service.
	 *
	 * @param identifier
	 *        the service identifier
	 * @param locale
	 *        the desired locale
	 * @return the validations
	 * @since 1.9
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.DATUM_STREAM_TAG)
	@Operation(operationId = "cloudDatumStreamValidationList",
			summary = "List validations of a datum stream service",
			description = """
					List the validations that a datum stream service can do on the data it collects. To
					turn a validation off, add its `id` to the `validationIgnore` setting of a datum
					stream. See [validation types](""" + UserApiDocs.CLOUD_INTEGRATIONS_GUIDE_URL + """
					#common-cloud-datum-stream-validation-types).
					""" + CloudIntegrationApiDocs.UNKNOWN_SERVICE_NOTE + "\n\n"
							+ CloudIntegrationApiDocs.LOCALE_NOTE,
			externalDocs = @ExternalDocumentation(description = "Datum Stream Validations list",
					url = UserApiDocs.CLOUD_INTEGRATIONS_API_URL + "#datum-stream-validations-list"))
	@ApiResponse(responseCode = "200", description = "The validations.",
			useReturnTypeSchema = true,
			content = @Content(
					examples = @ExampleObject(name = "list", summary = "The validations of a service",
							value = CloudIntegrationApiExamples.DATUM_STREAM_VALIDATIONS)))
	// @formatter:on
	@RequestMapping(value = "/services/datum-streams/validations", method = RequestMethod.GET)
	public Result<Iterable<LocalizedServiceInfo>> availableCloudDatumStreamValidations(
			@Parameter(description = "The `id` of the datum stream service to list the validations of.",
					example = "s10k.c2c.ds.sma") @RequestParam("identifier") String identifier,
			Locale locale) {
		final UserCloudIntegrationsBiz biz = biz();
		final CloudDatumStreamService service = biz.datumStreamService(identifier);
		if ( service == null ) {
			return success();
		}
		final var result = service.supportedValidations(locale);
		return success(result);
	}

	/*-=======================
	 * User Settings
	 *-======================= */

	/**
	 * Get the cloud integration settings of the account.
	 *
	 * @return the settings
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.INTEGRATION_TAG)
	@Operation(operationId = "cloudIntegrationSettingsView",
			summary = "View account settings",
			description = """
					View the cloud integration settings of the account, that apply to all cloud datum
					streams without settings of their own.

					The response has no `data` if there are none. In that case the default settings
					apply: datum are saved in SolarNetwork, and not published to SolarFlux.""",
			externalDocs = @ExternalDocumentation(description = "Settings view",
					url = UserApiDocs.CLOUD_INTEGRATIONS_API_URL + "#settings-view"))
	@ApiResponse(responseCode = "200", description = "The settings, if there are any.",
			useReturnTypeSchema = true,
			content = @Content(examples = {
							@ExampleObject(name = "settings", summary = "Settings",
							value = CloudIntegrationApiExamples.SETTINGS),
							@ExampleObject(name = "none", summary = "No settings",
							value = ApiExamples.SUCCESS) }))
	// @formatter:on
	@RequestMapping(value = "/settings", method = RequestMethod.GET)
	public Result<UserSettingsEntity> viewUserSettings() {
		final UserCloudIntegrationsBiz biz = biz();
		var result = biz.settingsForUser(getCurrentActorUserId());
		return success(result);
	}

	/**
	 * Save the cloud integration settings of the account.
	 *
	 * @param input
	 *        the settings to save
	 * @return the saved settings
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.INTEGRATION_TAG)
	@Operation(operationId = "cloudIntegrationSettingsSave",
			summary = "Save account settings",
			description = """
					Create or replace the cloud integration settings of the account, that apply to all
					cloud datum streams without settings of their own. A setting that is left out gets
					its default value.

					""" + UserApiDocs.UNRESTRICTED_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "Settings save",
					url = UserApiDocs.CLOUD_INTEGRATIONS_API_URL + "#settings-save"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "settings",
							summary = "Publish to SolarFlux as well",
							value = CloudIntegrationApiExamples.SETTINGS_INPUT)))
	@ApiResponse(responseCode = "200", description = "The saved settings.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "settings", summary = "Settings",
							value = CloudIntegrationApiExamples.SETTINGS)))
	// @formatter:on
	@RequestMapping(value = "/settings", method = RequestMethod.PUT)
	public Result<UserSettingsEntity> saveUserSettings(
			@Valid @RequestBody UserSettingsEntityInput input) {
		final UserCloudIntegrationsBiz biz = biz();
		return success(biz.saveSettings(getCurrentActorUserId(), input));
	}

	/**
	 * Delete the cloud integration settings of the account.
	 *
	 * @return an empty result
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.INTEGRATION_TAG)
	@Operation(operationId = "cloudIntegrationSettingsDelete",
			summary = "Delete account settings",
			description = """
					Delete the cloud integration settings of the account, so that the default settings
					apply again.

					""" + UserApiDocs.UNRESTRICTED_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "Settings delete",
					url = UserApiDocs.CLOUD_INTEGRATIONS_API_URL + "#settings-delete"))
	@ApiResponse(responseCode = "200", description = "The settings were deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(value = "/settings", method = RequestMethod.DELETE)
	public Result<Void> deleteUserSettings() {
		final UserCloudIntegrationsBiz biz = biz();
		biz.deleteSettings(getCurrentActorUserId());
		return success();
	}

	/*-=======================
	 * Integrations
	 *-======================= */

	/**
	 * List cloud integrations.
	 *
	 * @param filter
	 *        the search criteria
	 * @return the matching cloud integrations
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.INTEGRATION_TAG)
	@Operation(operationId = "cloudIntegrationList",
			summary = "List cloud integrations",
			description = """
					List the cloud integrations of the account that match optional search criteria,
					sorted by ID.""",
			externalDocs = @ExternalDocumentation(description = "Cloud Integration list",
					url = UserApiDocs.CLOUD_INTEGRATIONS_API_URL + "#cloud-integration-list"),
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
	public Result<FilterResults<CloudIntegrationConfiguration, UserLongCompositePK>> listCloudIntegrationConfigurations(
			BasicFilter filter) {
		final UserCloudIntegrationsBiz biz = biz();
		var result = biz.listConfigurationsForUser(getCurrentActorUserId(), filter,
				CloudIntegrationConfiguration.class);
		return success(result);
	}

	/**
	 * Create a cloud integration.
	 *
	 * @param input
	 *        the cloud integration to save
	 * @return the created cloud integration
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.INTEGRATION_TAG)
	@Operation(operationId = "cloudIntegrationCreate",
			summary = "Create a cloud integration",
			description = """
					Create a connection to a cloud service. The service and its settings are not checked:
					use the validate method to find out if the connection works.

					""" + CloudIntegrationApiDocs.SECRET_NOTE,
			externalDocs = @ExternalDocumentation(description = "Cloud Integration create",
					url = UserApiDocs.CLOUD_INTEGRATIONS_API_URL + "#cloud-integration-create"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "integration",
							summary = "A Locus Energy integration",
							value = CloudIntegrationApiExamples.INTEGRATION_INPUT)))
	@ApiResponse(responseCode = "201", description = "The created cloud integration, with its ID.",
			useReturnTypeSchema = true,
			headers = @Header(name = "Location",
					description = "The path of the created cloud integration.",
					schema = @Schema(type = "string",
							example = "/solaruser/api/v1/sec/user/c2c/integrations/1")),
			content = @Content(
					examples = @ExampleObject(name = "integration", summary = "A cloud integration",
							value = CloudIntegrationApiExamples.INTEGRATION)))
	// @formatter:on
	@RequestMapping(value = "/integrations", method = RequestMethod.POST)
	public ResponseEntity<Result<CloudIntegrationConfiguration>> createCloudIntegrationConfiguration(
			@Valid @RequestBody CloudIntegrationConfigurationInput input) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = UserLongCompositePK.unassignedEntityIdKey(getCurrentActorUserId());
		var result = biz.saveConfiguration(id, input);
		URI loc = uriWithoutHost(fromMethodCall(on(UserCloudIntegrationsController.class)
				.getCloudIntegrationConfiguration(result.getConfigId())));
		return ResponseEntity.created(loc).body(success(result));
	}

	/**
	 * Get a cloud integration.
	 *
	 * @param integrationId
	 *        the ID of the cloud integration
	 * @return the cloud integration
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.INTEGRATION_TAG)
	@Operation(operationId = "cloudIntegrationView",
			summary = "View a cloud integration",
			description = """
					View a cloud integration.
					""" + CloudIntegrationApiDocs.UNKNOWN_INTEGRATION_NOTE,
			externalDocs = @ExternalDocumentation(description = "Cloud Integration view",
					url = UserApiDocs.CLOUD_INTEGRATIONS_API_URL + "#cloud-integration-view"))
	@ApiResponse(responseCode = "200", description = "The cloud integration.",
			useReturnTypeSchema = true,
			content = @Content(
					examples = @ExampleObject(name = "integration", summary = "A cloud integration",
							value = CloudIntegrationApiExamples.INTEGRATION)))
	// @formatter:on
	@RequestMapping(value = "/integrations/{integrationId}", method = RequestMethod.GET)
	public Result<CloudIntegrationConfiguration> getCloudIntegrationConfiguration(
			@Parameter(description = "The ID of the cloud integration to view.",
					example = "1") @PathVariable Long integrationId) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongCompositePK(getCurrentActorUserId(), integrationId);
		return success(biz.configurationForId(id, CloudIntegrationConfiguration.class));
	}

	/**
	 * Update a cloud integration.
	 *
	 * @param integrationId
	 *        the ID of the cloud integration
	 * @param input
	 *        the cloud integration to save
	 * @return the saved cloud integration
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.INTEGRATION_TAG)
	@Operation(operationId = "cloudIntegrationUpdate",
			summary = "Update a cloud integration",
			description = """
					Replace a cloud integration with the complete one given.
					""" + CloudIntegrationApiDocs.UPDATE_NOTE + "\n"
							+ CloudIntegrationApiDocs.UNKNOWN_INTEGRATION_NOTE + "\n\n"
							+ CloudIntegrationApiDocs.SECRET_UPDATE_NOTE + "\n\n"
							+ CloudIntegrationApiDocs.URL_CHANGE_NOTE + "\n\n"
							+ CloudIntegrationApiDocs.INTEGRATION_DATUM_STREAM_PASSWORD_NOTE + """


					To change some settings only, use the method to merge settings.

					""" + CloudIntegrationApiDocs.SECRET_NOTE + "\n\n"
							+ CloudIntegrationApiDocs.ACCESS_TOKEN_NOTE + "\n\n"
							+ CloudIntegrationApiDocs.INTEGRATION_POLICY_NOTE,
			externalDocs = @ExternalDocumentation(description = "Cloud Integration update",
					url = UserApiDocs.CLOUD_INTEGRATIONS_API_URL + "#cloud-integration-update"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "integration",
							summary = "A Locus Energy integration",
							value = CloudIntegrationApiExamples.INTEGRATION_INPUT)))
	@ApiResponse(responseCode = "200", description = "The saved cloud integration.",
			useReturnTypeSchema = true,
			content = @Content(
					examples = @ExampleObject(name = "integration", summary = "A cloud integration",
							value = CloudIntegrationApiExamples.INTEGRATION)))
	// @formatter:on
	@RequestMapping(value = "/integrations/{integrationId}", method = RequestMethod.PUT)
	public Result<CloudIntegrationConfiguration> updateCloudIntegrationConfiguration(
			@Parameter(description = "The ID of the cloud integration to update.",
					example = "1") @PathVariable Long integrationId,
			@Valid @RequestBody CloudIntegrationConfigurationInput input) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongCompositePK(getCurrentActorUserId(), integrationId);
		return success(biz.saveConfiguration(id, input));
	}

	/**
	 * Merge settings into those of a cloud integration.
	 *
	 * @param integrationId
	 *        the ID of the cloud integration
	 * @param mode
	 *        the merge mode
	 * @param serviceProperties
	 *        the settings to merge
	 * @return the settings after the change
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.INTEGRATION_TAG)
	@Operation(operationId = "cloudIntegrationSettingsMerge",
			summary = "Merge settings of a cloud integration",
			description = """
					Change some settings of the service of a cloud integration.
					""" + CloudIntegrationApiDocs.MERGE_DESCRIPTION + "\n"
							+ CloudIntegrationApiDocs.UNKNOWN_INTEGRATION_NOTE + "\n\n"
							+ CloudIntegrationApiDocs.URL_CHANGE_NOTE + "\n\n"
							+ CloudIntegrationApiDocs.INTEGRATION_DATUM_STREAM_PASSWORD_NOTE + "\n\n"
							+ CloudIntegrationApiDocs.SECRET_NOTE + "\n\n"
							+ CloudIntegrationApiDocs.ACCESS_TOKEN_NOTE + "\n\n"
							+ CloudIntegrationApiDocs.INTEGRATION_POLICY_NOTE,
			externalDocs = @ExternalDocumentation(description = "Cloud Integration update service properties",
					url = UserApiDocs.CLOUD_INTEGRATIONS_API_URL + "#cloud-integration-update-service-properties"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(description = "The settings to change, by their keys.",
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					schema = @Schema(type = "object",
							additionalProperties = Schema.AdditionalPropertiesValue.TRUE),
					examples = @ExampleObject(name = "password", summary = "Change the password",
							value = CloudIntegrationApiExamples.INTEGRATION_PROPERTIES_INPUT)))
	@ApiResponse(responseCode = "200", description = "All settings after the change.", content = {
			@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					schema = @Schema(implementation = CloudServicePropertiesResultResponse.class),
					examples = @ExampleObject(name = "settings",
							summary = "The settings of an integration",
							value = CloudIntegrationApiExamples.INTEGRATION_PROPERTIES)),
			@Content(mediaType = MediaType.APPLICATION_CBOR_VALUE,
					schema = @Schema(implementation = CloudServicePropertiesResultResponse.class)) })
	// @formatter:on
	@RequestMapping(value = "/integrations/{integrationId}/serviceProperties",
			method = RequestMethod.PATCH)
	public Result<Map<String, ?>> mergeCloudIntegrationConfigurationServiceProperties(
			@Parameter(description = "The ID of the cloud integration to update.",
					example = "1") @PathVariable Long integrationId,
			@Parameter(description = CloudIntegrationApiDocs.MERGE_MODE,
					example = "Simple") @RequestParam(value = "mode", required = false,
							defaultValue = "Simple") MergeMode mode,
			@RequestBody Map<String, Object> serviceProperties) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongCompositePK(getCurrentActorUserId(), integrationId);
		return success(biz.mergeConfigurationServiceProperties(id, mode, serviceProperties,
				CloudIntegrationConfiguration.class));
	}

	/**
	 * Update the enabled status of a cloud integration.
	 *
	 * @param integrationId
	 *        the ID of the cloud integration
	 * @param enabled
	 *        the enabled status to set
	 * @return an empty result
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.INTEGRATION_TAG)
	@Operation(operationId = "cloudIntegrationEnable",
			summary = "Enable or disable a cloud integration",
			description = """
					Enable or disable a cloud integration. The controls of a disabled one do not get
					instructions. The poll and rake tasks of its enabled datum streams
					""" + CloudIntegrationApiDocs.DISABLE_NOTE + "\n"
							+ CloudIntegrationApiDocs.UNKNOWN_INTEGRATION_NOTE + "\n\n"
							+ CloudIntegrationApiDocs.INTEGRATION_POLICY_NOTE,
			externalDocs = @ExternalDocumentation(description = "Cloud Integration update enabled",
					url = UserApiDocs.CLOUD_INTEGRATIONS_API_URL + "#cloud-integration-update-enabled"))
	@ApiResponse(responseCode = "200", description = "The cloud integration was updated.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(value = "/integrations/{integrationId}/enabled/{enabled}",
			method = RequestMethod.POST)
	public Result<Void> enableCloudIntegrationConfiguration(
			@Parameter(description = "The ID of the cloud integration to update.",
					example = "1") @PathVariable Long integrationId,
			@Parameter(description = "`true` to enable, or `false` to disable.",
					example = "true") @PathVariable boolean enabled) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongCompositePK(getCurrentActorUserId(), integrationId);
		biz.updateConfigurationEnabled(id, enabled, CloudIntegrationConfiguration.class);
		return success();
	}

	/**
	 * Delete a cloud integration.
	 *
	 * @param integrationId
	 *        the ID of the cloud integration
	 * @return an empty result
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.INTEGRATION_TAG)
	@Operation(operationId = "cloudIntegrationDelete",
			summary = "Delete a cloud integration",
			description = """
					Delete a cloud integration, with its datum stream mappings, controls, and saved OAuth
					access tokens. Cloud datum streams that use one of the mappings are kept, without a
					mapping. A cloud integration that does not exist is ignored.

					""" + CloudIntegrationApiDocs.INTEGRATION_POLICY_NOTE,
			externalDocs = @ExternalDocumentation(description = "Cloud Integration delete",
					url = UserApiDocs.CLOUD_INTEGRATIONS_API_URL + "#cloud-integration-delete"))
	@ApiResponse(responseCode = "200", description = "The cloud integration was deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(value = "/integrations/{integrationId}", method = RequestMethod.DELETE)
	public Result<Void> deleteCloudIntegrationConfiguration(
			@Parameter(description = "The ID of the cloud integration to delete.",
					example = "1") @PathVariable Long integrationId) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongCompositePK(getCurrentActorUserId(), integrationId);
		biz.deleteConfiguration(id, CloudIntegrationConfiguration.class);
		return success();
	}

	/**
	 * Validate an integration service configuration.
	 *
	 * @param integrationId
	 *        the ID of the cloud integration
	 * @param locale
	 *        the desired locale
	 * @return the result of the validation
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.INTEGRATION_TAG)
	@Operation(operationId = "cloudIntegrationValidate",
			summary = "Validate a cloud integration",
			description = """
					Check the settings of a cloud integration, and connect to the cloud service with
					them.

					The response is a `200` as well if something is wrong: `success` is `false` then, and
					`message` and `errors` say what is wrong.
					""" + CloudIntegrationApiDocs.UNKNOWN_INTEGRATION_NOTE,
			externalDocs = @ExternalDocumentation(description = "Cloud Integration validate",
					url = UserApiDocs.CLOUD_INTEGRATIONS_API_URL + "#cloud-integration-validate"))
	@ApiResponse(responseCode = "200", description = "The result of the validation.",
			useReturnTypeSchema = true,
			content = @Content(examples = {
							@ExampleObject(name = "valid", summary = "The connection works",
							value = ApiExamples.SUCCESS),
							@ExampleObject(name = "invalid", summary = "A setting is missing",
							value = CloudIntegrationApiExamples.INTEGRATION_INVALID) }))
	// @formatter:on
	@RequestMapping(value = "/integrations/{integrationId}/validate", method = RequestMethod.GET)
	public Result<Void> validateIntegrationConfiguration(
			@Parameter(description = "The ID of the cloud integration to validate.",
					example = "1") @PathVariable Long integrationId,
			Locale locale) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongCompositePK(getCurrentActorUserId(), integrationId);
		return biz.validateIntegrationConfigurationForId(id, locale);
	}

	/*-=======================
	 * Datum Data Values
	 *-======================= */

	/**
	 * List the data values for a datum stream service and an optional filter.
	 *
	 * @param integrationId
	 *        the ID of the cloud integration
	 * @param datumStreamServiceIdentifier
	 *        the service identifier of the {@link CloudDatumStreamService} to
	 *        use, or {@code null} for the first one available
	 * @param req
	 *        the HTTP request to obtain filter parameters from
	 * @return the values
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.INTEGRATION_TAG)
	@Operation(operationId = "cloudIntegrationDataValueList",
			summary = "List data values for datum streams",
			description = """
					List the data that a cloud service has, to use in datum stream mappings.

					""" + CloudIntegrationApiDocs.DATA_VALUES_DESCRIPTION + """


					Each datum stream service has its own filters: the list data filters method gives
					their names. The parameters here are the ones of all services together. If the
					service has `dataValuesRequireDatumStream` set to `true`, then `datumStreamId` is
					needed as well.

					""" + CloudIntegrationApiDocs.UNKNOWN_INTEGRATION_NOTE + """

					A datum stream service that the cloud integration does not support gets a `422`
					response, or a `403` if it does not exist, or does not use this integration.""",
			externalDocs = @ExternalDocumentation(description = "Cloud Integration data values",
					url = UserApiDocs.CLOUD_INTEGRATIONS_API_URL + "#cloud-integration-data-values"),
			parameters = {
					@Parameter(name = "datumStreamId", in = ParameterIn.QUERY,
							description = "The ID of the cloud datum stream to use the settings of, for services that need one.",
							schema = @Schema(type = "string")),
					@Parameter(name = "siteId", in = ParameterIn.QUERY,
							description = "A site identifier.",
							schema = @Schema(type = "string")),
					@Parameter(name = "systemId", in = ParameterIn.QUERY,
							description = "A system identifier.",
							schema = @Schema(type = "string")),
					@Parameter(name = "deviceType", in = ParameterIn.QUERY,
							description = "A device type.",
							schema = @Schema(type = "string")),
					@Parameter(name = "deviceId", in = ParameterIn.QUERY,
							description = "A device identifier.",
							schema = @Schema(type = "string")),
					@Parameter(name = "componentId", in = ParameterIn.QUERY,
							description = "A component identifier.",
							schema = @Schema(type = "string")) })
	@ApiResponse(responseCode = "200", description = "The data values.",
			useReturnTypeSchema = true,
			content = @Content(examples = {
							@ExampleObject(name = "sites",
									summary = "The first level, without a filter",
							value = CloudIntegrationApiExamples.DATA_VALUES_SITES),
							@ExampleObject(name = "measurements", summary = "The last level",
							value = CloudIntegrationApiExamples.DATA_VALUES_MEASUREMENTS) }))
	// @formatter:on
	@RequestMapping(value = { "/integrations/{integrationId}/datum-data-values",
			"/integrations/{integrationId}/data-values" }, method = RequestMethod.GET)
	public Result<Iterable<CloudDataValue>> listCloudDatumStreamDataValues(
			@Parameter(description = "The ID of the cloud integration.",
					example = "1") @PathVariable Long integrationId,
			@Parameter(description = """
					The `id` of the datum stream service to use, if the cloud service has more than one.
					The first one is used if this is left out.""",
					example = "s10k.c2c.ds.locus") @RequestParam(value = "datumStreamServiceIdentifier",
							required = false) String datumStreamServiceIdentifier,
			@Parameter(hidden = true) WebRequest req) {
		final UserCloudIntegrationsBiz biz = biz();
		var filter = new LinkedHashMap<String, Object>(4);
		for ( Iterator<String> itr = req.getParameterNames(); itr.hasNext(); ) {
			String param = itr.next();
			if ( "datumStreamServiceIdentifier".equals(param) ) {
				continue;
			}
			Object val = req.getParameter(param);
			if ( val != null ) {
				filter.put(param, val);
			}
		}
		var result = biz.listDatumStreamDataValues(
				new UserLongCompositePK(getCurrentActorUserId(), integrationId),
				datumStreamServiceIdentifier, filter);
		return success(result);
	}

	/*-=======================
	 * Datum Stream Mapping
	 *-======================= */

	/**
	 * List datum stream mappings.
	 *
	 * @param filter
	 *        the search criteria
	 * @return the matching mappings
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.DATUM_STREAM_TAG)
	@Operation(operationId = "cloudDatumStreamMappingList",
			summary = "List datum stream mappings",
			description = """
					List the datum stream mappings of the account that match optional search criteria,
					sorted by ID.

					""" + CloudIntegrationApiDocs.LIST_POLICY_NOTE,
			externalDocs = @ExternalDocumentation(description = "Cloud Datum Stream Mapping list",
					url = UserApiDocs.CLOUD_INTEGRATIONS_API_URL + "#cloud-datum-stream-mapping-list"),
			parameters = {
					@Parameter(name = "filter", description = "The search criteria.",
							schema = @Schema(implementation = CloudDatumStreamMappingFindParameters.class),
							style = ParameterStyle.FORM, explode = Explode.TRUE) })
	@ApiResponse(responseCode = "200", description = "The matching datum stream mappings.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "list", summary = "One mapping",
							value = CloudIntegrationApiExamples.MAPPING_LIST)))
	// @formatter:on
	@RequestMapping(value = "/datum-stream-mappings", method = RequestMethod.GET)
	public Result<FilterResults<CloudDatumStreamMappingConfiguration, UserLongCompositePK>> listCloudDatumStreamMappingConfigurations(
			BasicFilter filter) {
		final UserCloudIntegrationsBiz biz = biz();
		var result = biz.listConfigurationsForUser(getCurrentActorUserId(), filter,
				CloudDatumStreamMappingConfiguration.class);
		return success(result);
	}

	/**
	 * Create a datum stream mapping.
	 *
	 * @param input
	 *        the mapping to save
	 * @return the created mapping
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.DATUM_STREAM_TAG)
	@Operation(operationId = "cloudDatumStreamMappingCreate",
			summary = "Create a datum stream mapping",
			description = """
					Create a datum stream mapping, without any properties.
					A cloud integration that the account does not have
					""" + CloudIntegrationApiDocs.UNKNOWN_REFERENCE_NOTE,
			externalDocs = @ExternalDocumentation(description = "Cloud Datum Stream Mapping create",
					url = UserApiDocs.CLOUD_INTEGRATIONS_API_URL + "#cloud-datum-stream-mapping-create"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "mapping", summary = "A mapping",
							value = CloudIntegrationApiExamples.MAPPING_INPUT)))
	@ApiResponse(responseCode = "201", description = "The created datum stream mapping, with its ID.",
			useReturnTypeSchema = true,
			headers = @Header(name = "Location",
					description = "The path of the created datum stream mapping.",
					schema = @Schema(type = "string",
							example = "/solaruser/api/v1/sec/user/c2c/datum-stream-mappings/1")),
			content = @Content(examples = @ExampleObject(name = "mapping", summary = "A mapping",
							value = CloudIntegrationApiExamples.MAPPING)))
	// @formatter:on
	@RequestMapping(value = "/datum-stream-mappings", method = RequestMethod.POST)
	public ResponseEntity<Result<CloudDatumStreamMappingConfiguration>> createCloudDatumStreamMappingConfiguration(
			@Valid @RequestBody CloudDatumStreamMappingConfigurationInput input) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = UserLongCompositePK.unassignedEntityIdKey(getCurrentActorUserId());
		var result = biz.saveConfiguration(id, input);
		URI loc = uriWithoutHost(fromMethodCall(on(UserCloudIntegrationsController.class)
				.getCloudDatumStreamMappingConfiguration(result.getConfigId())));
		return ResponseEntity.created(loc).body(success(result));
	}

	/**
	 * Get a datum stream mapping.
	 *
	 * @param datumStreamMappingId
	 *        the ID of the datum stream mapping
	 * @return the mapping
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.DATUM_STREAM_TAG)
	@Operation(operationId = "cloudDatumStreamMappingView",
			summary = "View a datum stream mapping",
			description = """
					View a datum stream mapping, without its properties.
					""" + CloudIntegrationApiDocs.UNKNOWN_MAPPING_NOTE + "\n\n"
							+ CloudIntegrationApiDocs.MAPPING_POLICY_NOTE,
			externalDocs = @ExternalDocumentation(description = "Cloud Datum Stream Mapping view",
					url = UserApiDocs.CLOUD_INTEGRATIONS_API_URL + "#cloud-datum-stream-mapping-view"))
	@ApiResponse(responseCode = "200", description = "The datum stream mapping.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "mapping", summary = "A mapping",
							value = CloudIntegrationApiExamples.MAPPING)))
	// @formatter:on
	@RequestMapping(value = "/datum-stream-mappings/{datumStreamMappingId}", method = RequestMethod.GET)
	public Result<CloudDatumStreamMappingConfiguration> getCloudDatumStreamMappingConfiguration(
			@Parameter(description = "The ID of the datum stream mapping to view.",
					example = "1") @PathVariable Long datumStreamMappingId) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongCompositePK(getCurrentActorUserId(), datumStreamMappingId);
		return success(biz.configurationForId(id, CloudDatumStreamMappingConfiguration.class));
	}

	/**
	 * Update a datum stream mapping.
	 *
	 * @param datumStreamMappingId
	 *        the ID of the datum stream mapping
	 * @param input
	 *        the mapping to save
	 * @return the saved mapping
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.DATUM_STREAM_TAG)
	@Operation(operationId = "cloudDatumStreamMappingUpdate",
			summary = "Update a datum stream mapping",
			description = """
					Replace a datum stream mapping with the complete one given. Its properties are kept.
					""" + CloudIntegrationApiDocs.UNKNOWN_MAPPING_NOTE + """

					A cloud integration that the account does not have
					""" + CloudIntegrationApiDocs.UNKNOWN_REFERENCE_NOTE + "\n\n"
							+ CloudIntegrationApiDocs.MAPPING_DATUM_STREAM_PASSWORD_NOTE + "\n\n"
							+ CloudIntegrationApiDocs.MAPPING_CHANGE_NOTE,
			externalDocs = @ExternalDocumentation(description = "Cloud Datum Stream Mapping update",
					url = UserApiDocs.CLOUD_INTEGRATIONS_API_URL + "#cloud-datum-stream-mapping-update"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "mapping", summary = "A mapping",
							value = CloudIntegrationApiExamples.MAPPING_INPUT)))
	@ApiResponse(responseCode = "200", description = "The saved datum stream mapping.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "mapping", summary = "A mapping",
							value = CloudIntegrationApiExamples.MAPPING)))
	// @formatter:on
	@RequestMapping(value = "/datum-stream-mappings/{datumStreamMappingId}", method = RequestMethod.PUT)
	public Result<CloudDatumStreamMappingConfiguration> updateCloudDatumStreamMappingConfiguration(
			@Parameter(description = "The ID of the datum stream mapping to update.",
					example = "1") @PathVariable Long datumStreamMappingId,
			@Valid @RequestBody CloudDatumStreamMappingConfigurationInput input) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongCompositePK(getCurrentActorUserId(), datumStreamMappingId);
		return success(biz.saveConfiguration(id, input));
	}

	/**
	 * Merge details into those of a datum stream mapping.
	 *
	 * @param datumStreamMappingId
	 *        the ID of the datum stream mapping
	 * @param mode
	 *        the merge mode
	 * @param serviceProperties
	 *        the settings to merge
	 * @return the details after the change
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.DATUM_STREAM_TAG)
	@Operation(operationId = "cloudDatumStreamMappingSettingsMerge",
			summary = "Merge details of a datum stream mapping",
			description = """
					Change some of the extra details, the `serviceProperties`, of a datum stream mapping.
					""" + CloudIntegrationApiDocs.MERGE_DESCRIPTION + "\n"
							+ CloudIntegrationApiDocs.UNKNOWN_MAPPING_NOTE + "\n\n"
							+ CloudIntegrationApiDocs.MAPPING_CHANGE_NOTE,
			externalDocs = @ExternalDocumentation(description = "Cloud Datum Stream Mapping update service properties",
					url = UserApiDocs.CLOUD_INTEGRATIONS_API_URL + "#cloud-datum-stream-mapping-update-service-properties"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(description = "The details to change, by their keys.",
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					schema = @Schema(type = "object",
							additionalProperties = Schema.AdditionalPropertiesValue.TRUE),
					examples = @ExampleObject(name = "note", summary = "Add a note",
							value = CloudIntegrationApiExamples.MAPPING_PROPERTIES_INPUT)))
	@ApiResponse(responseCode = "200", description = "All details after the change.", content = {
			@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					schema = @Schema(implementation = CloudServicePropertiesResultResponse.class),
					examples = @ExampleObject(name = "details", summary = "The details of a mapping",
							value = CloudIntegrationApiExamples.MAPPING_PROPERTIES)),
			@Content(mediaType = MediaType.APPLICATION_CBOR_VALUE,
					schema = @Schema(implementation = CloudServicePropertiesResultResponse.class)) })
	// @formatter:on
	@RequestMapping(value = "/datum-stream-mappings/{datumStreamMappingId}/serviceProperties",
			method = RequestMethod.PATCH)
	public Result<Map<String, ?>> mergeCloudDatumStreamMappingConfigurationServiceProperties(
			@Parameter(description = "The ID of the datum stream mapping to update.",
					example = "1") @PathVariable Long datumStreamMappingId,
			@Parameter(description = CloudIntegrationApiDocs.MERGE_MODE,
					example = "Simple") @RequestParam(value = "mode", required = false,
							defaultValue = "Simple") MergeMode mode,
			@RequestBody Map<String, Object> serviceProperties) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongCompositePK(getCurrentActorUserId(), datumStreamMappingId);
		return success(biz.mergeConfigurationServiceProperties(id, mode, serviceProperties,
				CloudDatumStreamMappingConfiguration.class));
	}

	/**
	 * Delete a datum stream mapping.
	 *
	 * @param datumStreamMappingId
	 *        the ID of the datum stream mapping
	 * @return an empty result
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.DATUM_STREAM_TAG)
	@Operation(operationId = "cloudDatumStreamMappingDelete",
			summary = "Delete a datum stream mapping",
			description = """
					Delete a datum stream mapping, with its properties. Cloud datum streams that use it
					are kept, without a mapping. A mapping that does not exist is ignored.

					""" + CloudIntegrationApiDocs.MAPPING_CHANGE_NOTE,
			externalDocs = @ExternalDocumentation(description = "Cloud Datum Stream Mapping delete",
					url = UserApiDocs.CLOUD_INTEGRATIONS_API_URL + "#cloud-datum-stream-mapping-delete"))
	@ApiResponse(responseCode = "200", description = "The datum stream mapping was deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(value = "/datum-stream-mappings/{datumStreamMappingId}",
			method = RequestMethod.DELETE)
	public Result<Void> deleteCloudDatumStreamMappingConfiguration(
			@Parameter(description = "The ID of the datum stream mapping to delete.",
					example = "1") @PathVariable Long datumStreamMappingId) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongCompositePK(getCurrentActorUserId(), datumStreamMappingId);
		biz.deleteConfiguration(id, CloudDatumStreamMappingConfiguration.class);
		return success();
	}

	/*-=================================
	 * Datum Stream Mapping / Properties
	 *-================================= */

	/**
	 * List the properties of a datum stream mapping.
	 *
	 * @param datumStreamMappingId
	 *        the ID of the datum stream mapping
	 * @param filter
	 *        the search criteria
	 * @return the matching properties
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.DATUM_STREAM_TAG)
	@Operation(operationId = "cloudDatumStreamPropertyList",
			summary = "List properties of a datum stream mapping",
			description = """
					List the properties of a datum stream mapping that match optional search criteria,
					sorted by index. The list is empty for a mapping that does not exist.

					""" + CloudIntegrationApiDocs.LIST_POLICY_NOTE,
			externalDocs = @ExternalDocumentation(description = "Cloud Datum Stream Mapping Property list",
					url = UserApiDocs.CLOUD_INTEGRATIONS_API_URL + "#cloud-datum-stream-mapping-property-list"),
			parameters = {
					@Parameter(name = "filter", description = "The search criteria.",
							schema = @Schema(implementation = CloudDatumStreamPropertyFindParameters.class),
							style = ParameterStyle.FORM, explode = Explode.TRUE) })
	@ApiResponse(responseCode = "200", description = "The matching properties.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "list", summary = "Two properties",
							value = CloudIntegrationApiExamples.PROPERTY_LIST)))
	// @formatter:on
	@RequestMapping(value = "/datum-stream-mappings/{datumStreamMappingId}/properties",
			method = RequestMethod.GET)
	public Result<FilterResults<CloudDatumStreamPropertyConfiguration, UserLongIntegerCompositePK>> listCloudDatumStreamPropertyConfigurations(
			@Parameter(description = "The ID of the datum stream mapping.",
					example = "1") @PathVariable Long datumStreamMappingId,
			BasicFilter filter) {
		final UserCloudIntegrationsBiz biz = biz();
		filter.setDatumStreamMappingId(datumStreamMappingId);
		var result = biz.listConfigurationsForUser(getCurrentActorUserId(), filter,
				CloudDatumStreamPropertyConfiguration.class);
		return success(result);
	}

	/**
	 * Replace all properties of a datum stream mapping.
	 *
	 * @param datumStreamMappingId
	 *        the ID of the datum stream mapping
	 * @param inputs
	 *        the properties to save
	 * @return the saved properties
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.DATUM_STREAM_TAG)
	@Operation(operationId = "cloudDatumStreamPropertyReplaceAll",
			summary = "Replace all properties of a datum stream mapping",
			description = """
					Delete all properties of a datum stream mapping, and save the ones given, in order,
					with an index that starts at `0`. An empty list deletes all properties. See the guide
					about
					""" + CloudIntegrationApiDocs.EXPRESSIONS_LINK + """

					for properties with the value type `s`.
					A mapping that the account does not have
					""" + CloudIntegrationApiDocs.UNKNOWN_REFERENCE_NOTE + "\n\n"
							+ CloudIntegrationApiDocs.EXPRESSION_TOKEN_NOTE + "\n\n"
							+ CloudIntegrationApiDocs.MAPPING_CHANGE_NOTE,
			externalDocs = @ExternalDocumentation(description = "Cloud Datum Stream Mapping Property create",
					url = UserApiDocs.CLOUD_INTEGRATIONS_API_URL + "#cloud-datum-stream-mapping-property-create"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "properties",
							summary = "A reference and an expression",
							value = CloudIntegrationApiExamples.PROPERTIES_INPUT)))
	@ApiResponse(responseCode = "200", description = "The saved properties.",
			useReturnTypeSchema = true,
			content = @Content(
					examples = @ExampleObject(name = "properties", summary = "The saved properties",
							value = CloudIntegrationApiExamples.PROPERTIES)))
	// @formatter:on
	@RequestMapping(value = "/datum-stream-mappings/{datumStreamMappingId}/properties",
			method = RequestMethod.POST)
	public Result<List<CloudDatumStreamPropertyConfiguration>> replaceCloudDatumStreamPropertyConfigurations(
			@Parameter(description = "The ID of the datum stream mapping.",
					example = "1") @PathVariable Long datumStreamMappingId,
			@RequestBody List<@NotNull @Valid CloudDatumStreamPropertyConfigurationInput> inputs) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongCompositePK(getCurrentActorUserId(), datumStreamMappingId);
		var result = biz.replaceDatumStreamPropertyConfiguration(id, inputs);
		return success(result);
	}

	/**
	 * Get a property of a datum stream mapping.
	 *
	 * @param datumStreamMappingId
	 *        the ID of the datum stream mapping
	 * @param index
	 *        the index of the property
	 * @return the property
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.DATUM_STREAM_TAG)
	@Operation(operationId = "cloudDatumStreamPropertyView",
			summary = "View a property of a datum stream mapping",
			description = """
					View a property of a datum stream mapping.
					""" + CloudIntegrationApiDocs.UNKNOWN_PROPERTY_NOTE + "\n\n"
							+ CloudIntegrationApiDocs.MAPPING_POLICY_NOTE,
			externalDocs = @ExternalDocumentation(description = "Cloud integrations guide",
					url = UserApiDocs.CLOUD_INTEGRATIONS_GUIDE_URL))
	@ApiResponse(responseCode = "200", description = "The property.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "property", summary = "A property",
							value = CloudIntegrationApiExamples.PROPERTY)))
	// @formatter:on
	@RequestMapping(value = "/datum-stream-mappings/{datumStreamMappingId}/properties/{index}",
			method = RequestMethod.GET)
	public Result<CloudDatumStreamPropertyConfiguration> getCloudDatumStreamPropertyConfiguration(
			@Parameter(description = "The ID of the datum stream mapping.",
					example = "1") @PathVariable Long datumStreamMappingId,
			@Parameter(description = "The position of the property in the mapping.",
					example = "0") @PathVariable Integer index) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongIntegerCompositePK(getCurrentActorUserId(), datumStreamMappingId, index);
		return success(biz.configurationForId(id, CloudDatumStreamPropertyConfiguration.class));
	}

	/**
	 * Save a property of a datum stream mapping.
	 *
	 * @param datumStreamMappingId
	 *        the ID of the datum stream mapping
	 * @param index
	 *        the index of the property
	 * @param input
	 *        the property to save
	 * @return the saved property
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.DATUM_STREAM_TAG)
	@Operation(operationId = "cloudDatumStreamPropertySave",
			summary = "Save a property of a datum stream mapping",
			description = """
					Create a property of a datum stream mapping, or replace the one with the same index.
					See the guide about
					""" + CloudIntegrationApiDocs.EXPRESSIONS_LINK + """

					for properties with the value type `s`.
					A mapping that the account does not have
					""" + CloudIntegrationApiDocs.UNKNOWN_REFERENCE_NOTE + "\n\n"
							+ CloudIntegrationApiDocs.EXPRESSION_TOKEN_NOTE + "\n\n"
							+ CloudIntegrationApiDocs.MAPPING_CHANGE_NOTE,
			externalDocs = @ExternalDocumentation(description = "Cloud Datum Stream Mapping Property save",
					url = UserApiDocs.CLOUD_INTEGRATIONS_API_URL + "#cloud-datum-stream-mapping-property-save"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "property", summary = "A property in other units",
							value = CloudIntegrationApiExamples.PROPERTY_INPUT)))
	@ApiResponse(responseCode = "200", description = "The saved property.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "property", summary = "A property",
							value = CloudIntegrationApiExamples.PROPERTY)))
	// @formatter:on
	@RequestMapping(value = "/datum-stream-mappings/{datumStreamMappingId}/properties/{index}",
			method = RequestMethod.PUT)
	public Result<CloudDatumStreamPropertyConfiguration> updateCloudDatumStreamPropertyConfiguration(
			@Parameter(description = "The ID of the datum stream mapping.",
					example = "1") @PathVariable Long datumStreamMappingId,
			@Parameter(description = "The position of the property in the mapping.",
					example = "0") @PathVariable @Min(0) @Max(Short.MAX_VALUE) Integer index,
			@Valid @RequestBody CloudDatumStreamPropertyConfigurationInput input) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongIntegerCompositePK(getCurrentActorUserId(), datumStreamMappingId, index);
		return success(biz.saveConfiguration(id, input));
	}

	/**
	 * Update the enabled status of a property of a datum stream mapping.
	 *
	 * @param datumStreamMappingId
	 *        the ID of the datum stream mapping
	 * @param index
	 *        the index of the property
	 * @param enabled
	 *        the enabled status to set
	 * @return an empty result
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.DATUM_STREAM_TAG)
	@Operation(operationId = "cloudDatumStreamPropertyEnable",
			summary = "Enable or disable a property of a datum stream mapping",
			description = """
					Enable or disable a property of a datum stream mapping. The data of a disabled
					property is not collected.
					""" + CloudIntegrationApiDocs.UNKNOWN_PROPERTY_NOTE + "\n\n"
							+ CloudIntegrationApiDocs.MAPPING_CHANGE_NOTE,
			externalDocs = @ExternalDocumentation(description = "Cloud Datum Stream Mapping Property update enabled",
					url = UserApiDocs.CLOUD_INTEGRATIONS_API_URL + "#cloud-datum-stream-mapping-property-update-enabled"))
	@ApiResponse(responseCode = "200", description = "The property was updated.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(
			value = "/datum-stream-mappings/{datumStreamMappingId}/properties/{index}/enabled/{enabled}",
			method = RequestMethod.POST)
	public Result<Void> enableCloudDatumStreamPropertyConfiguration(
			@Parameter(description = "The ID of the datum stream mapping.",
					example = "1") @PathVariable Long datumStreamMappingId,
			@Parameter(description = "The position of the property in the mapping.",
					example = "0") @PathVariable Integer index,
			@Parameter(description = "`true` to enable, or `false` to disable.",
					example = "true") @PathVariable boolean enabled) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongIntegerCompositePK(getCurrentActorUserId(), datumStreamMappingId, index);
		biz.updateConfigurationEnabled(id, enabled, CloudDatumStreamPropertyConfiguration.class);
		return success();
	}

	/**
	 * Delete a property of a datum stream mapping.
	 *
	 * @param datumStreamMappingId
	 *        the ID of the datum stream mapping
	 * @param index
	 *        the index of the property
	 * @return an empty result
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.DATUM_STREAM_TAG)
	@Operation(operationId = "cloudDatumStreamPropertyDelete",
			summary = "Delete a property of a datum stream mapping",
			description = """
					Delete a property of a datum stream mapping. The other properties keep their index. A
					property that does not exist is ignored.

					""" + CloudIntegrationApiDocs.MAPPING_CHANGE_NOTE,
			externalDocs = @ExternalDocumentation(description = "Cloud Datum Stream Mapping Property delete",
					url = UserApiDocs.CLOUD_INTEGRATIONS_API_URL + "#cloud-datum-stream-mapping-property-delete"))
	@ApiResponse(responseCode = "200", description = "The property was deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(value = "/datum-stream-mappings/{datumStreamMappingId}/properties/{index}",
			method = RequestMethod.DELETE)
	public Result<Void> deleteCloudDatumStreamPropertyConfiguration(
			@Parameter(description = "The ID of the datum stream mapping.",
					example = "1") @PathVariable Long datumStreamMappingId,
			@Parameter(description = "The position of the property in the mapping.",
					example = "0") @PathVariable Integer index) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongIntegerCompositePK(getCurrentActorUserId(), datumStreamMappingId, index);
		biz.deleteConfiguration(id, CloudDatumStreamPropertyConfiguration.class);
		return success();
	}

	/*-=======================
	 * Datum Stream
	 *-======================= */

	/**
	 * List cloud datum streams.
	 *
	 * @param filter
	 *        the search criteria
	 * @return the matching cloud datum streams
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.DATUM_STREAM_TAG)
	@Operation(operationId = "cloudDatumStreamList",
			summary = "List cloud datum streams",
			description = """
					List the cloud datum streams of the account that match optional search criteria,
					sorted by ID. A source ID also matches the sources in the `sourceIdMap` and
					`virtualSourceIds` settings of a datum stream.

					""" + CloudIntegrationApiDocs.LIST_POLICY_NOTE,
			externalDocs = @ExternalDocumentation(description = "Cloud Datum Stream list",
					url = UserApiDocs.CLOUD_INTEGRATIONS_API_URL + "#cloud-datum-stream-list"),
			parameters = {
					@Parameter(name = "filter", description = "The search criteria.",
							schema = @Schema(implementation = CloudDatumStreamFindParameters.class),
							style = ParameterStyle.FORM, explode = Explode.TRUE) })
	@ApiResponse(responseCode = "200", description = "The matching cloud datum streams.",
			useReturnTypeSchema = true,
			content = @Content(
					examples = @ExampleObject(name = "list", summary = "One cloud datum stream",
							value = CloudIntegrationApiExamples.DATUM_STREAM_LIST)))
	// @formatter:on
	@RequestMapping(value = "/datum-streams", method = RequestMethod.GET)
	public Result<FilterResults<CloudDatumStreamConfiguration, UserLongCompositePK>> listCloudDatumStreamConfigurations(
			BasicFilter filter) {
		final UserCloudIntegrationsBiz biz = biz();
		var result = biz.listConfigurationsForUser(getCurrentActorUserId(), filter,
				CloudDatumStreamConfiguration.class);
		return success(result);
	}

	/**
	 * Create a cloud datum stream.
	 *
	 * @param input
	 *        the cloud datum stream to save
	 * @return the created cloud datum stream
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.DATUM_STREAM_TAG)
	@Operation(operationId = "cloudDatumStreamCreate",
			summary = "Create a cloud datum stream",
			description = """
					Create a cloud datum stream. It does not collect data until it has a poll task: use
					the save poll task method to start one.

					The datum stream service must be one of the cloud integration of the mapping. Its
					settings are not checked: use the list datum method to find out if they work.
					A mapping that the account does not have
					""" + CloudIntegrationApiDocs.UNKNOWN_REFERENCE_NOTE + """

					A node of another account gets a `403` response.

					""" + CloudIntegrationApiDocs.DATUM_STREAM_POLICY_NOTE + "\n\n"
							+ CloudIntegrationApiDocs.DATUM_STREAM_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "Cloud Datum Stream create",
					url = UserApiDocs.CLOUD_INTEGRATIONS_API_URL + "#cloud-datum-stream-create"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "stream", summary = "A Locus Energy meter",
							value = CloudIntegrationApiExamples.DATUM_STREAM_INPUT)))
	@ApiResponse(responseCode = "201", description = "The created cloud datum stream, with its ID.",
			useReturnTypeSchema = true,
			headers = @Header(name = "Location",
					description = "The path of the created cloud datum stream.",
					schema = @Schema(type = "string",
							example = "/solaruser/api/v1/sec/user/c2c/datum-streams/1")),
			content = @Content(
					examples = @ExampleObject(name = "stream", summary = "A cloud datum stream",
							value = CloudIntegrationApiExamples.DATUM_STREAM)))
	// @formatter:on
	@RequestMapping(value = "/datum-streams", method = RequestMethod.POST)
	public ResponseEntity<Result<CloudDatumStreamConfiguration>> createCloudDatumStreamConfiguration(
			@Valid @RequestBody CloudDatumStreamConfigurationInput input) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = UserLongCompositePK.unassignedEntityIdKey(getCurrentActorUserId());
		var result = biz.saveConfiguration(id, input);
		URI loc = uriWithoutHost(fromMethodCall(on(UserCloudIntegrationsController.class)
				.getCloudDatumStreamConfiguration(result.getConfigId())));
		return ResponseEntity.created(loc).body(success(result));
	}

	/**
	 * Get a cloud datum stream.
	 *
	 * @param datumStreamId
	 *        the ID of the cloud datum stream
	 * @return the cloud datum stream
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.DATUM_STREAM_TAG)
	@Operation(operationId = "cloudDatumStreamView",
			summary = "View a cloud datum stream",
			description = """
					View a cloud datum stream.
					""" + CloudIntegrationApiDocs.UNKNOWN_DATUM_STREAM_NOTE + "\n\n"
							+ CloudIntegrationApiDocs.DATUM_STREAM_POLICY_NOTE,
			externalDocs = @ExternalDocumentation(description = "Cloud Datum Stream view",
					url = UserApiDocs.CLOUD_INTEGRATIONS_API_URL + "#cloud-datum-stream-view"))
	@ApiResponse(responseCode = "200", description = "The cloud datum stream.",
			useReturnTypeSchema = true,
			content = @Content(
					examples = @ExampleObject(name = "stream", summary = "A cloud datum stream",
							value = CloudIntegrationApiExamples.DATUM_STREAM)))
	// @formatter:on
	@RequestMapping(value = "/datum-streams/{datumStreamId}", method = RequestMethod.GET)
	public Result<CloudDatumStreamConfiguration> getCloudDatumStreamConfiguration(
			@Parameter(description = "The ID of the cloud datum stream to view.",
					example = "1") @PathVariable Long datumStreamId) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongCompositePK(getCurrentActorUserId(), datumStreamId);
		return success(biz.configurationForId(id, CloudDatumStreamConfiguration.class));
	}

	/**
	 * Update a cloud datum stream.
	 *
	 * @param datumStreamId
	 *        the ID of the cloud datum stream
	 * @param input
	 *        the cloud datum stream to save
	 * @return the saved cloud datum stream
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.DATUM_STREAM_TAG)
	@Operation(operationId = "cloudDatumStreamUpdate",
			summary = "Update a cloud datum stream",
			description = """
					Replace a cloud datum stream with the complete one given, with all of its settings.
					""" + CloudIntegrationApiDocs.UPDATE_NOTE + "\n"
							+ CloudIntegrationApiDocs.UNKNOWN_DATUM_STREAM_NOTE + """

					A mapping that the account does not have
					""" + CloudIntegrationApiDocs.UNKNOWN_REFERENCE_NOTE + "\n\n"
							+ CloudIntegrationApiDocs.SECRET_UPDATE_NOTE + "\n\n"
							+ CloudIntegrationApiDocs.DATUM_STREAM_PASSWORD_NOTE + "\n\n"
							+ CloudIntegrationApiDocs.DATUM_STREAM_CHANGE_NOTE + "\n\n"
							+ CloudIntegrationApiDocs.DATUM_STREAM_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "Cloud Datum Stream update",
					url = UserApiDocs.CLOUD_INTEGRATIONS_API_URL + "#cloud-datum-stream-update"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "stream", summary = "A Locus Energy meter",
							value = CloudIntegrationApiExamples.DATUM_STREAM_INPUT)))
	@ApiResponse(responseCode = "200", description = "The saved cloud datum stream.",
			useReturnTypeSchema = true,
			content = @Content(
					examples = @ExampleObject(name = "stream", summary = "A cloud datum stream",
							value = CloudIntegrationApiExamples.DATUM_STREAM)))
	// @formatter:on
	@RequestMapping(value = "/datum-streams/{datumStreamId}", method = RequestMethod.PUT)
	public Result<CloudDatumStreamConfiguration> updateCloudDatumStreamConfiguration(
			@Parameter(description = "The ID of the cloud datum stream to update.",
					example = "1") @PathVariable Long datumStreamId,
			@Valid @RequestBody CloudDatumStreamConfigurationInput input) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongCompositePK(getCurrentActorUserId(), datumStreamId);
		return success(biz.saveConfiguration(id, input));
	}

	/**
	 * Merge service settings into those of a cloud datum stream.
	 *
	 * @param datumStreamId
	 *        the ID of the cloud datum stream
	 * @param mode
	 *        the merge mode
	 * @param serviceProperties
	 *        the settings to merge
	 * @return the service settings after the change
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.DATUM_STREAM_TAG)
	@Operation(operationId = "cloudDatumStreamSettingsMerge",
			summary = "Merge service settings of a cloud datum stream",
			description = """
					Change some settings of the service, the `serviceProperties`, of a cloud datum
					stream.
					""" + CloudIntegrationApiDocs.MERGE_DESCRIPTION + "\n"
							+ CloudIntegrationApiDocs.UNKNOWN_DATUM_STREAM_NOTE + "\n\n"
							+ CloudIntegrationApiDocs.DATUM_STREAM_PASSWORD_NOTE + "\n\n"
							+ CloudIntegrationApiDocs.DATUM_STREAM_CHANGE_NOTE + "\n\n"
							+ CloudIntegrationApiDocs.DATUM_STREAM_TOKEN_NOTE,
			externalDocs = @ExternalDocumentation(description = "Cloud Datum Stream update service properties",
					url = UserApiDocs.CLOUD_INTEGRATIONS_API_URL + "#cloud-datum-stream-update-service-properties"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(description = "The settings to change, by their keys.",
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					schema = @Schema(type = "object",
							additionalProperties = Schema.AdditionalPropertiesValue.TRUE),
					examples = @ExampleObject(name = "placeholder",
							summary = "Change a placeholder, with mode RecursiveObjects",
							value = CloudIntegrationApiExamples.DATUM_STREAM_PROPERTIES_INPUT)))
	@ApiResponse(responseCode = "200", description = "All service settings after the change.",
			content = {
			@Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					schema = @Schema(implementation = CloudServicePropertiesResultResponse.class),
					examples = @ExampleObject(name = "settings",
							summary = "The service settings of a datum stream",
							value = CloudIntegrationApiExamples.DATUM_STREAM_PROPERTIES)),
			@Content(mediaType = MediaType.APPLICATION_CBOR_VALUE,
					schema = @Schema(implementation = CloudServicePropertiesResultResponse.class)) })
	// @formatter:on
	@RequestMapping(value = "/datum-streams/{datumStreamId}/serviceProperties",
			method = RequestMethod.PATCH)
	public Result<Map<String, ?>> mergeCloudDatumStreamConfigurationServiceProperties(
			@Parameter(description = "The ID of the cloud datum stream to update.",
					example = "1") @PathVariable Long datumStreamId,
			@Parameter(description = CloudIntegrationApiDocs.MERGE_MODE,
					example = "Simple") @RequestParam(value = "mode", required = false,
							defaultValue = "Simple") MergeMode mode,
			@RequestBody Map<String, Object> serviceProperties) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongCompositePK(getCurrentActorUserId(), datumStreamId);
		return success(biz.mergeConfigurationServiceProperties(id, mode, serviceProperties,
				CloudDatumStreamConfiguration.class));
	}

	/**
	 * Update the enabled status of a cloud datum stream.
	 *
	 * @param datumStreamId
	 *        the ID of the cloud datum stream
	 * @param enabled
	 *        the enabled status to set
	 * @return an empty result
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.DATUM_STREAM_TAG)
	@Operation(operationId = "cloudDatumStreamEnable",
			summary = "Enable or disable a cloud datum stream",
			description = """
					Enable or disable a cloud datum stream. Its poll and rake tasks
					""" + CloudIntegrationApiDocs.DISABLE_NOTE + """

					They are not started while its cloud integration is disabled.
					""" + CloudIntegrationApiDocs.UNKNOWN_DATUM_STREAM_NOTE + "\n\n"
							+ CloudIntegrationApiDocs.DATUM_STREAM_CHANGE_NOTE,
			externalDocs = @ExternalDocumentation(description = "Cloud Datum Stream update enabled",
					url = UserApiDocs.CLOUD_INTEGRATIONS_API_URL + "#cloud-datum-stream-update-enabled"))
	@ApiResponse(responseCode = "200", description = "The cloud datum stream was updated.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(value = "/datum-streams/{datumStreamId}/enabled/{enabled}",
			method = RequestMethod.POST)
	public Result<Void> enableCloudDatumStreamConfiguration(
			@Parameter(description = "The ID of the cloud datum stream to update.",
					example = "1") @PathVariable Long datumStreamId,
			@Parameter(description = "`true` to enable, or `false` to disable.",
					example = "true") @PathVariable boolean enabled) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongCompositePK(getCurrentActorUserId(), datumStreamId);
		biz.updateConfigurationEnabled(id, enabled, CloudDatumStreamConfiguration.class);
		return success();
	}

	/**
	 * Delete a cloud datum stream.
	 *
	 * @param datumStreamId
	 *        the ID of the cloud datum stream
	 * @return an empty result
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.DATUM_STREAM_TAG)
	@Operation(operationId = "cloudDatumStreamDelete",
			summary = "Delete a cloud datum stream",
			description = """
					Delete a cloud datum stream, with its settings, poll task, and rake tasks. The datum
					it collected are kept. A cloud datum stream that does not exist is ignored.

					""" + CloudIntegrationApiDocs.DATUM_STREAM_CHANGE_NOTE,
			externalDocs = @ExternalDocumentation(description = "Cloud Datum Stream delete",
					url = UserApiDocs.CLOUD_INTEGRATIONS_API_URL + "#cloud-datum-stream-delete"))
	@ApiResponse(responseCode = "200", description = "The cloud datum stream was deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(value = "/datum-streams/{datumStreamId}", method = RequestMethod.DELETE)
	public Result<Void> deleteCloudDatumStreamConfiguration(
			@Parameter(description = "The ID of the cloud datum stream to delete.",
					example = "1") @PathVariable Long datumStreamId) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongCompositePK(getCurrentActorUserId(), datumStreamId);
		biz.deleteConfiguration(id, CloudDatumStreamConfiguration.class);
		return success();
	}

	/*-=======================
	 * Datum Stream Settings
	 *-======================= */

	/**
	 * Get the default settings of cloud datum streams.
	 *
	 * @return the default settings
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.DATUM_STREAM_TAG)
	@Operation(operationId = "cloudDatumStreamDefaultSettingsView",
			summary = "View default settings",
			description = """
					View the settings that are used for cloud datum streams if there are none for the
					datum stream, nor for the account.""",
			externalDocs = @ExternalDocumentation(description = "Cloud Datum Stream Settings defaults view",
					url = UserApiDocs.CLOUD_INTEGRATIONS_API_URL + "#cloud-datum-stream-settings-defaults-view"))
	@ApiResponse(responseCode = "200", description = "The default settings.",
			useReturnTypeSchema = true,
			content = @Content(
					examples = @ExampleObject(name = "settings", summary = "Default settings",
							value = CloudIntegrationApiExamples.DATUM_STREAM_DEFAULT_SETTINGS)))
	// @formatter:on
	@RequestMapping(value = "/datum-streams/default-settings", method = RequestMethod.GET)
	public Result<CloudDatumStreamSettings> getDefaultCloudDatumStreamSettings() {
		final UserCloudIntegrationsBiz biz = biz();
		return success(biz.defaultDatumStreamSettings());
	}

	/**
	 * Get the settings of a cloud datum stream.
	 *
	 * @param datumStreamId
	 *        the ID of the cloud datum stream
	 * @return the settings
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.DATUM_STREAM_TAG)
	@Operation(operationId = "cloudDatumStreamPublishSettingsView",
			summary = "View settings of a cloud datum stream",
			description = """
					View the settings of a cloud datum stream. One without settings gets a `403`
					response: the settings of the account apply then, or the default ones.

					""" + CloudIntegrationApiDocs.DATUM_STREAM_POLICY_NOTE,
			externalDocs = @ExternalDocumentation(description = "Cloud Datum Stream Settings view",
					url = UserApiDocs.CLOUD_INTEGRATIONS_API_URL + "#cloud-datum-stream-settings-view"))
	@ApiResponse(responseCode = "200", description = "The settings.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "settings", summary = "Settings",
							value = CloudIntegrationApiExamples.DATUM_STREAM_SETTINGS)))
	// @formatter:on
	@RequestMapping(value = "/datum-streams/{datumStreamId}/settings", method = RequestMethod.GET)
	public Result<CloudDatumStreamSettingsEntity> getCloudDatumStreamSettings(
			@Parameter(description = "The ID of the cloud datum stream to view the settings of.",
					example = "1") @PathVariable Long datumStreamId) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongCompositePK(getCurrentActorUserId(), datumStreamId);
		return success(biz.configurationForId(id, CloudDatumStreamSettingsEntity.class));
	}

	/**
	 * List the settings of cloud datum streams.
	 *
	 * @param filter
	 *        the search criteria
	 * @return the matching settings
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.DATUM_STREAM_TAG)
	@Operation(operationId = "cloudDatumStreamPublishSettingsList",
			summary = "List settings of cloud datum streams",
			description = """
					List the settings of the cloud datum streams of the account that match optional
					search criteria, sorted by cloud datum stream ID. Datum streams without settings are
					not in the list.

					""" + CloudIntegrationApiDocs.LIST_POLICY_NOTE,
			externalDocs = @ExternalDocumentation(description = "Cloud Datum Stream Settings list",
					url = UserApiDocs.CLOUD_INTEGRATIONS_API_URL + "#cloud-datum-stream-settings-list"),
			parameters = {
					@Parameter(name = "filter", description = "The search criteria.",
							schema = @Schema(implementation = CloudDatumStreamSettingsFindParameters.class),
							style = ParameterStyle.FORM, explode = Explode.TRUE) })
	@ApiResponse(responseCode = "200", description = "The matching settings.",
			useReturnTypeSchema = true,
			content = @Content(
					examples = @ExampleObject(name = "list", summary = "The settings of one datum stream",
							value = CloudIntegrationApiExamples.DATUM_STREAM_SETTINGS_LIST)))
	// @formatter:on
	@RequestMapping(value = "/datum-streams/settings", method = RequestMethod.GET)
	public Result<FilterResults<CloudDatumStreamSettingsEntity, UserLongCompositePK>> listCloudDatumStreamSettings(
			BasicFilter filter) {
		final UserCloudIntegrationsBiz biz = biz();
		var result = biz.listConfigurationsForUser(getCurrentActorUserId(), filter,
				CloudDatumStreamSettingsEntity.class);
		return success(result);
	}

	/**
	 * Save the settings of a cloud datum stream.
	 *
	 * @param datumStreamId
	 *        the ID of the cloud datum stream
	 * @param input
	 *        the settings to save
	 * @return the saved settings
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.DATUM_STREAM_TAG)
	@Operation(operationId = "cloudDatumStreamPublishSettingsSave",
			summary = "Save settings of a cloud datum stream",
			description = """
					Create or replace the settings of a cloud datum stream. They are used instead of the
					settings of the account. A setting that is left out gets its default value, not that
					of the account.
					A cloud datum stream that the account does not have
					""" + CloudIntegrationApiDocs.UNKNOWN_REFERENCE_NOTE + "\n\n"
							+ CloudIntegrationApiDocs.DATUM_STREAM_CHANGE_NOTE,
			externalDocs = @ExternalDocumentation(description = "Cloud Datum Stream Settings save",
					url = UserApiDocs.CLOUD_INTEGRATIONS_API_URL + "#cloud-datum-stream-settings-save"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "settings",
							summary = "Publish to SolarFlux as well",
							value = CloudIntegrationApiExamples.SETTINGS_INPUT)))
	@ApiResponse(responseCode = "200", description = "The saved settings.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "settings", summary = "Settings",
							value = CloudIntegrationApiExamples.DATUM_STREAM_SETTINGS)))
	// @formatter:on
	@RequestMapping(value = "/datum-streams/{datumStreamId}/settings", method = RequestMethod.PUT)
	public Result<CloudDatumStreamSettingsEntity> saveCloudDatumStreamSettings(
			@Parameter(description = "The ID of the cloud datum stream to save the settings of.",
					example = "1") @PathVariable Long datumStreamId,
			@Valid @RequestBody CloudDatumStreamSettingsEntityInput input) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongCompositePK(getCurrentActorUserId(), datumStreamId);
		return success(biz.saveConfiguration(id, input));
	}

	/**
	 * Delete the settings of a cloud datum stream.
	 *
	 * @param datumStreamId
	 *        the ID of the cloud datum stream
	 * @return an empty result
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.DATUM_STREAM_TAG)
	@Operation(operationId = "cloudDatumStreamPublishSettingsDelete",
			summary = "Delete settings of a cloud datum stream",
			description = """
					Delete the settings of a cloud datum stream, so that the settings of the account
					apply, or the default ones. A cloud datum stream without settings is ignored.

					""" + CloudIntegrationApiDocs.DATUM_STREAM_CHANGE_NOTE,
			externalDocs = @ExternalDocumentation(description = "Cloud Datum Stream Settings delete",
					url = UserApiDocs.CLOUD_INTEGRATIONS_API_URL + "#cloud-datum-stream-settings-delete"))
	@ApiResponse(responseCode = "200", description = "The settings were deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(value = "/datum-streams/{datumStreamId}/settings", method = RequestMethod.DELETE)
	public Result<Void> deleteCloudDatumStreamSettings(
			@Parameter(description = "The ID of the cloud datum stream to delete the settings of.",
					example = "1") @PathVariable Long datumStreamId) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongCompositePK(getCurrentActorUserId(), datumStreamId);
		biz.deleteConfiguration(id, CloudDatumStreamSettingsEntity.class);
		return success();
	}

	/*-=======================
	 * Datum Stream datum
	 *-======================= */

	/**
	 * List the latest datum of a cloud datum stream.
	 *
	 * @param datumStreamId
	 *        the ID of the cloud datum stream
	 * @return the datum
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.DATUM_STREAM_TAG)
	@Operation(operationId = "cloudDatumStreamLatestDatumList",
			summary = "List latest datum of a cloud datum stream",
			description = """
					Get the latest data from the cloud service, as the datum they would be saved as.
					Nothing is saved. Devices that did not report lately, such as inverters at night, are
					left out.
					""" + CloudIntegrationApiDocs.UNKNOWN_DATUM_STREAM_NOTE + "\n\n" + """
					If the security policy of the token is limited to some nodes, it must allow the node
					of the datum stream, or the response is a `403`. If it is limited to some sources,
					only datum of those are listed.
					""" + CloudIntegrationApiDocs.DATUM_STREAM_TOKEN_DENIED_NOTE,
			externalDocs = @ExternalDocumentation(description = "Cloud Datum Stream datum view latest",
					url = UserApiDocs.CLOUD_INTEGRATIONS_API_URL + "#cloud-datum-stream-datum-view-latest"))
	@ApiResponse(responseCode = "200", description = "The latest datum.",
			useReturnTypeSchema = true,
			content = @Content(examples = {
							@ExampleObject(name = "node", summary = "The datum of a node",
							value = CloudIntegrationApiExamples.LATEST_NODE_DATUM),
							@ExampleObject(name = "location", summary = "The datum of a location",
							value = CloudIntegrationApiExamples.LATEST_LOCATION_DATUM) }))
	// @formatter:on
	@RequestMapping(value = "/datum-streams/{datumStreamId}/latest-datum", method = RequestMethod.GET)
	public Result<Iterable<Datum>> cloudDatumStreamLatestDatum(
			@Parameter(description = "The ID of the cloud datum stream.",
					example = "1") @PathVariable Long datumStreamId) {
		final UserCloudIntegrationsBiz biz = biz();
		return success(biz.latestDatumStreamDatumForId(
				new UserLongCompositePK(getCurrentActorUserId(), datumStreamId)));
	}

	/**
	 * List the datum of a cloud datum stream for a range of dates.
	 *
	 * @param datumStreamId
	 *        the ID of the cloud datum stream
	 * @param filter
	 *        the search criteria
	 * @return the datum
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.DATUM_STREAM_TAG)
	@Operation(operationId = "cloudDatumStreamDatumList",
			summary = "List datum of a cloud datum stream",
			description = """
					Get data from the cloud service for a range of dates, as the datum they would be
					saved as. Nothing is saved.

					Most services need both dates: a request without one of them gets a `422` response.
					Some cloud services give data for a short range only: `usedQueryFilter` has the dates
					that were used, and `nextQueryFilter` the ones to get the next part with. Services
					with `arbitraryDateRangesSupported` set to `false` ignore the dates.
					""" + CloudIntegrationApiDocs.UNKNOWN_DATUM_STREAM_NOTE + "\n\n" + """
					If the security policy of the token is limited to some nodes, it must allow the node
					of the datum stream, or the response is a `403`. If it is limited to some sources,
					only datum of those are listed.
					""" + CloudIntegrationApiDocs.DATUM_STREAM_TOKEN_DENIED_NOTE,
			externalDocs = @ExternalDocumentation(description = "Cloud Datum Stream datum list",
					url = UserApiDocs.CLOUD_INTEGRATIONS_API_URL + "#cloud-datum-stream-datum-list"),
			parameters = {
					@Parameter(name = "filter", description = "The search criteria.",
							schema = @Schema(implementation = CloudDatumFindParameters.class),
							style = ParameterStyle.FORM, explode = Explode.TRUE) })
	@ApiResponse(responseCode = "200", description = "The datum.",
			useReturnTypeSchema = true,
			content = @Content(
					examples = @ExampleObject(name = "datum", summary = "The first part of a day",
							value = CloudIntegrationApiExamples.DATUM)))
	// @formatter:on
	@RequestMapping(value = "/datum-streams/{datumStreamId}/datum", method = RequestMethod.GET)
	public Result<CloudDatumStreamQueryResult> cloudDatumStreamListDatum(
			@Parameter(description = "The ID of the cloud datum stream.",
					example = "1") @PathVariable Long datumStreamId,
			BasicQueryFilter filter) {
		final UserCloudIntegrationsBiz biz = biz();
		return success(biz.listDatumStreamDatum(
				new UserLongCompositePK(getCurrentActorUserId(), datumStreamId), filter));
	}

	/*-=======================
	 * Datum Stream Poll Tasks
	 *-======================= */

	/**
	 * List poll tasks.
	 *
	 * @param filter
	 *        the search criteria
	 * @return the matching tasks
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.DATUM_STREAM_TAG)
	@Operation(operationId = "cloudDatumStreamPollTaskList",
			summary = "List poll tasks",
			description = """
					List the poll tasks of the account that match optional search criteria, sorted by
					cloud datum stream ID.

					""" + CloudIntegrationApiDocs.LIST_POLICY_NOTE,
			externalDocs = @ExternalDocumentation(description = "Cloud Datum Stream Poll Task list",
					url = UserApiDocs.CLOUD_INTEGRATIONS_API_URL + "#cloud-datum-stream-poll-task-list"),
			parameters = {
					@Parameter(name = "filter", description = "The search criteria.",
							schema = @Schema(implementation = CloudDatumStreamPollTaskFindParameters.class),
							style = ParameterStyle.FORM, explode = Explode.TRUE) })
	@ApiResponse(responseCode = "200", description = "The matching poll tasks.",
			useReturnTypeSchema = true,
			content = @Content(
					examples = @ExampleObject(name = "list", summary = "A waiting and a stopped task",
							value = CloudIntegrationApiExamples.POLL_TASK_LIST)))
	// @formatter:on
	@RequestMapping(value = "/datum-stream-poll-tasks", method = RequestMethod.GET)
	public Result<FilterResults<CloudDatumStreamPollTaskEntity, UserLongCompositePK>> listCloudDatumStreamPollTasks(
			BasicFilter filter) {
		final UserCloudIntegrationsBiz biz = biz();
		var result = biz.listDatumStreamPollTasksForUser(getCurrentActorUserId(), filter);
		return success(result);
	}

	/**
	 * Save the poll task of a cloud datum stream.
	 *
	 * @param datumStreamId
	 *        the ID of the cloud datum stream
	 * @param input
	 *        the task to save
	 * @return the saved task
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.DATUM_STREAM_TAG)
	@Operation(operationId = "cloudDatumStreamPollTaskSave",
			summary = "Save a poll task",
			description = """
					Create or replace the poll task of a cloud datum stream. With state `q` it collects
					data from `startAt` on, at the times of the `schedule` of the datum stream.

					""" + CloudIntegrationApiDocs.TASK_STATE_NOTE + "\n\n"
							+ CloudIntegrationApiDocs.REQUIRED_STATES_NOTE + """

					With `requiredStates` a cloud datum stream without a poll task gets a `403` response.
					Without it, a cloud datum stream that the account does not have
					""" + CloudIntegrationApiDocs.UNKNOWN_REFERENCE_NOTE + "\n\n"
							+ CloudIntegrationApiDocs.DATUM_STREAM_POLICY_NOTE,
			externalDocs = @ExternalDocumentation(description = "Cloud Datum Stream Poll Task save",
					url = UserApiDocs.CLOUD_INTEGRATIONS_API_URL + "#cloud-datum-stream-poll-task-save"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = {
							@ExampleObject(name = "start", summary = "Start to collect data",
							value = CloudIntegrationApiExamples.POLL_TASK_INPUT),
							@ExampleObject(name = "stop", summary = "Stop a waiting task",
							value = CloudIntegrationApiExamples.POLL_TASK_STOP_INPUT) }))
	@ApiResponse(responseCode = "200", description = "The saved poll task.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "task", summary = "A poll task",
							value = CloudIntegrationApiExamples.POLL_TASK)))
	// @formatter:on
	@RequestMapping(value = "/datum-stream-poll-tasks/{datumStreamId}", method = RequestMethod.PUT)
	public Result<CloudDatumStreamPollTaskEntity> updateCloudDatumStreamPollTask(
			@Parameter(description = "The ID of the cloud datum stream to save the poll task of.",
					example = "1") @PathVariable Long datumStreamId,
			@Valid @RequestBody CloudDatumStreamPollTaskEntityInput input) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongCompositePK(getCurrentActorUserId(), datumStreamId);
		BasicClaimableJobState[] requiredStates = null;
		if ( input.getRequiredStates() != null && !input.getRequiredStates().isEmpty() ) {
			requiredStates = input.getRequiredStates().toArray(BasicClaimableJobState[]::new);
		}
		return success(biz.saveDatumStreamPollTask(id, input, requiredStates));
	}

	/**
	 * Delete the poll task of a cloud datum stream.
	 *
	 * @param datumStreamId
	 *        the ID of the cloud datum stream
	 * @return an empty result
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.DATUM_STREAM_TAG)
	@Operation(operationId = "cloudDatumStreamPollTaskDelete",
			summary = "Delete a poll task",
			description = """
					Delete the poll task of a cloud datum stream, so that it does not collect data any
					more. A cloud datum stream without a poll task is ignored.

					""" + CloudIntegrationApiDocs.DATUM_STREAM_POLICY_NOTE,
			externalDocs = @ExternalDocumentation(description = "Cloud Datum Stream Poll Task delete",
					url = UserApiDocs.CLOUD_INTEGRATIONS_API_URL + "#cloud-datum-stream-poll-task-delete"))
	@ApiResponse(responseCode = "200", description = "The poll task was deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(value = "/datum-stream-poll-tasks/{datumStreamId}", method = RequestMethod.DELETE)
	public Result<Void> deleteCloudDatumStreamPollTask(
			@Parameter(description = "The ID of the cloud datum stream to delete the poll task of.",
					example = "1") @PathVariable Long datumStreamId) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongCompositePK(getCurrentActorUserId(), datumStreamId);
		biz.deleteDatumStreamPollTask(id);
		return success();
	}

	/**
	 * Update the state of the poll task of a cloud datum stream.
	 *
	 * @param datumStreamId
	 *        the ID of the cloud datum stream
	 * @param input
	 *        the state to save
	 * @return the task
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.DATUM_STREAM_TAG)
	@Operation(operationId = "cloudDatumStreamPollTaskStateSave",
			summary = "Start or stop a poll task",
			description = """
					Start the poll task of a cloud datum stream with state `q`, or stop it with `c`.

					""" + CloudIntegrationApiDocs.TASK_STATE_NOTE + "\n\n"
							+ CloudIntegrationApiDocs.REQUIRED_STATES_NOTE + "\n"
							+ CloudIntegrationApiDocs.UNKNOWN_TASK_NOTE + "\n\n"
							+ CloudIntegrationApiDocs.DATUM_STREAM_POLICY_NOTE,
			externalDocs = @ExternalDocumentation(description = "Cloud Datum Stream Poll Task update state",
					url = UserApiDocs.CLOUD_INTEGRATIONS_API_URL + "#cloud-datum-stream-poll-task-update-state"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = {
							@ExampleObject(name = "start", summary = "Start a task",
							value = CloudIntegrationApiExamples.TASK_STATE_INPUT),
							@ExampleObject(name = "stop", summary = "Stop a waiting task",
							value = CloudIntegrationApiExamples.TASK_STATE_STOP_INPUT) }))
	@ApiResponse(responseCode = "200", description = "The poll task.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "task", summary = "A poll task",
							value = CloudIntegrationApiExamples.POLL_TASK)))
	// @formatter:on
	@RequestMapping(value = "/datum-stream-poll-tasks/{datumStreamId}/state",
			method = RequestMethod.POST)
	public Result<CloudDatumStreamPollTaskEntity> updateCloudDatumStreamPollTaskState(
			@Parameter(description = "The ID of the cloud datum stream to update the poll task of.",
					example = "1") @PathVariable Long datumStreamId,
			@Valid @RequestBody CloudDatumStreamPollTaskStateInput input) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongCompositePK(getCurrentActorUserId(), datumStreamId);
		BasicClaimableJobState[] requiredStates = null;
		if ( input.getRequiredStates() != null && !input.getRequiredStates().isEmpty() ) {
			requiredStates = input.getRequiredStates().toArray(BasicClaimableJobState[]::new);
		}
		return success(biz.updateDatumStreamPollTaskState(id, input.getState(), requiredStates));
	}

	/*-=======================
	 * Datum Stream Rake Tasks
	 *-======================= */

	/**
	 * List rake tasks.
	 *
	 * @param filter
	 *        the search criteria
	 * @return the matching tasks
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.DATUM_STREAM_TAG)
	@Operation(operationId = "cloudDatumStreamRakeTaskList",
			summary = "List rake tasks",
			description = """
					List the rake tasks of the account that match optional search criteria, sorted by ID.

					""" + CloudIntegrationApiDocs.LIST_POLICY_NOTE,
			externalDocs = @ExternalDocumentation(description = "Cloud Datum Stream Rake Task list",
					url = UserApiDocs.CLOUD_INTEGRATIONS_API_URL + "#cloud-datum-stream-rake-task-list"),
			parameters = {
					@Parameter(name = "filter", description = "The search criteria.",
							schema = @Schema(implementation = CloudDatumStreamRakeTaskFindParameters.class),
							style = ParameterStyle.FORM, explode = Explode.TRUE) })
	@ApiResponse(responseCode = "200", description = "The matching rake tasks.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "list", summary = "One rake task",
							value = CloudIntegrationApiExamples.RAKE_TASK_LIST)))
	// @formatter:on
	@RequestMapping(value = "/datum-stream-rake-tasks", method = RequestMethod.GET)
	public Result<FilterResults<CloudDatumStreamRakeTaskEntity, UserLongCompositePK>> listCloudDatumStreamRakeTasks(
			BasicFilter filter) {
		final UserCloudIntegrationsBiz biz = biz();
		var result = biz.listDatumStreamRakeTasksForUser(getCurrentActorUserId(), filter);
		return success(result);
	}

	/**
	 * Create a rake task.
	 *
	 * @param input
	 *        the task to save
	 * @return the created task
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.DATUM_STREAM_TAG)
	@Operation(operationId = "cloudDatumStreamRakeTaskCreate",
			summary = "Create a rake task",
			description = """
					Create a rake task for a cloud datum stream. With an `offset` of `P1D` it compares
					the data of a day ago with the cloud service each day, and saves what has changed. A
					datum stream can have any number of rake tasks. Datum with the tag `synthetic` are
					not changed.

					""" + CloudIntegrationApiDocs.TASK_STATE_NOTE + """


					A cloud datum stream that the account does not have
					""" + CloudIntegrationApiDocs.UNKNOWN_REFERENCE_NOTE + "\n\n"
							+ CloudIntegrationApiDocs.DATUM_STREAM_POLICY_NOTE,
			externalDocs = @ExternalDocumentation(description = "Cloud Datum Stream Rake Task create",
					url = UserApiDocs.CLOUD_INTEGRATIONS_API_URL + "#cloud-datum-stream-rake-task-create"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "task", summary = "Compare after one day",
							value = CloudIntegrationApiExamples.RAKE_TASK_INPUT)))
	@ApiResponse(responseCode = "201", description = "The created rake task, with its ID.",
			useReturnTypeSchema = true,
			headers = @Header(name = "Location", description = "The path of the created rake task.",
					schema = @Schema(type = "string",
							example = "/solaruser/api/v1/sec/user/c2c/datum-stream-rake-tasks/1")),
			content = @Content(examples = @ExampleObject(name = "task", summary = "A rake task",
							value = CloudIntegrationApiExamples.RAKE_TASK)))
	// @formatter:on
	@RequestMapping(value = "/datum-stream-rake-tasks", method = RequestMethod.POST)
	public ResponseEntity<Result<CloudDatumStreamRakeTaskEntity>> createCloudDatumStreamRakeTask(
			@Valid @RequestBody CloudDatumStreamRakeTaskEntityInput input) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = UserLongCompositePK.unassignedEntityIdKey(getCurrentActorUserId());
		var result = biz.saveDatumStreamRakeTask(id, input);
		URI loc = uriWithoutHost(fromMethodCall(on(UserCloudIntegrationsController.class)
				.getCloudDatumStreamRakeTask(result.getConfigId())));
		return ResponseEntity.created(loc).body(success(result));
	}

	/**
	 * Replace all rake tasks of a cloud datum stream.
	 *
	 * @param datumStreamId
	 *        the ID of the cloud datum stream
	 * @param inputs
	 *        the tasks to save
	 * @return the saved tasks
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.DATUM_STREAM_TAG)
	@Operation(operationId = "cloudDatumStreamRakeTaskReplaceAll",
			summary = "Replace all rake tasks of a cloud datum stream",
			description = """
					Delete all rake tasks of a cloud datum stream, and create the ones given. An empty
					list deletes all rake tasks.
					A cloud datum stream that the account does not have
					""" + CloudIntegrationApiDocs.UNKNOWN_REFERENCE_NOTE + "\n\n"
							+ CloudIntegrationApiDocs.DATUM_STREAM_POLICY_NOTE,
			externalDocs = @ExternalDocumentation(description = "Cloud Datum Stream Rake Task Datum Stream bulk create",
					url = UserApiDocs.CLOUD_INTEGRATIONS_API_URL + "#cloud-datum-stream-rake-task-datum-stream-bulk-create"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = @ExampleObject(name = "tasks",
							summary = "Compare after one day and after a week",
							value = CloudIntegrationApiExamples.RAKE_TASKS_INPUT)))
	@ApiResponse(responseCode = "200", description = "The saved rake tasks, with their IDs.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "tasks", summary = "Two rake tasks",
							value = CloudIntegrationApiExamples.RAKE_TASKS)))
	// @formatter:on
	@RequestMapping(value = "/datum-stream-rake-tasks/{datumStreamId}/tasks",
			method = RequestMethod.POST)
	public Result<List<CloudDatumStreamRakeTaskEntity>> replaceCloudDatumStreamRakeTasks(
			@Parameter(description = "The ID of the cloud datum stream to replace the rake tasks of.",
					example = "1") @PathVariable Long datumStreamId,
			@RequestBody List<@NotNull @Valid CloudDatumStreamRakeTaskEntityBaseInput> inputs) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongCompositePK(getCurrentActorUserId(), datumStreamId);
		var result = biz.replaceDatumStreamRakeTasks(id, inputs);
		return success(result);
	}

	/**
	 * Get a rake task.
	 *
	 * @param taskId
	 *        the ID of the task
	 * @return the task
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.DATUM_STREAM_TAG)
	@Operation(operationId = "cloudDatumStreamRakeTaskView",
			summary = "View a rake task",
			description = """
					View a rake task.
					""" + CloudIntegrationApiDocs.UNKNOWN_TASK_NOTE + """

					So does one of a datum stream that the security policy of the token does not allow.""",
			externalDocs = @ExternalDocumentation(description = "Cloud Datum Stream Rake Task view",
					url = UserApiDocs.CLOUD_INTEGRATIONS_API_URL + "#cloud-datum-stream-rake-task-view"))
	@ApiResponse(responseCode = "200", description = "The rake task.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "task", summary = "A rake task",
							value = CloudIntegrationApiExamples.RAKE_TASK)))
	// @formatter:on
	@RequestMapping(value = "/datum-stream-rake-tasks/{taskId}", method = RequestMethod.GET)
	public Result<CloudDatumStreamRakeTaskEntity> getCloudDatumStreamRakeTask(@Parameter(
			description = "The ID of the task to view.", example = "1") @PathVariable Long taskId) {
		final UserCloudIntegrationsBiz biz = biz();
		final BasicFilter filter = new BasicFilter();
		filter.setTaskId(taskId);
		var result = biz.listDatumStreamRakeTasksForUser(getCurrentActorUserId(), filter);
		if ( result.getReturnedResultCount() < 1 ) {
			throw new AuthorizationException(AuthorizationException.Reason.UNKNOWN_OBJECT, taskId);
		}
		return success(result.iterator().next());
	}

	/**
	 * Update a rake task.
	 *
	 * @param taskId
	 *        the ID of the task
	 * @param input
	 *        the task to save
	 * @return the saved task
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.DATUM_STREAM_TAG)
	@Operation(operationId = "cloudDatumStreamRakeTaskUpdate",
			summary = "Update a rake task",
			description = """
					Replace a rake task with the complete one given.

					""" + CloudIntegrationApiDocs.TASK_STATE_NOTE + "\n\n"
							+ CloudIntegrationApiDocs.REQUIRED_STATES_NOTE + "\n"
							+ CloudIntegrationApiDocs.UNKNOWN_TASK_NOTE + """

					A cloud datum stream that the account does not have
					""" + CloudIntegrationApiDocs.UNKNOWN_REFERENCE_NOTE + "\n\n"
							+ CloudIntegrationApiDocs.DATUM_STREAM_POLICY_NOTE,
			externalDocs = @ExternalDocumentation(description = "Cloud Datum Stream Rake Task update",
					url = UserApiDocs.CLOUD_INTEGRATIONS_API_URL + "#cloud-datum-stream-rake-task-update"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = {
							@ExampleObject(name = "task", summary = "Compare after one day",
							value = CloudIntegrationApiExamples.RAKE_TASK_INPUT),
							@ExampleObject(name = "stop", summary = "Stop a waiting task",
							value = CloudIntegrationApiExamples.RAKE_TASK_STOP_INPUT) }))
	@ApiResponse(responseCode = "200", description = "The saved rake task.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "task", summary = "A rake task",
							value = CloudIntegrationApiExamples.RAKE_TASK)))
	// @formatter:on
	@RequestMapping(value = "/datum-stream-rake-tasks/{taskId}", method = RequestMethod.PUT)
	public Result<CloudDatumStreamRakeTaskEntity> updateCloudDatumStreamRakeTask(
			@Parameter(description = "The ID of the task to update.",
					example = "1") @PathVariable Long taskId,
			@Valid @RequestBody CloudDatumStreamRakeTaskEntityInput input) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongCompositePK(getCurrentActorUserId(), taskId);
		BasicClaimableJobState[] requiredStates = null;
		if ( input.getRequiredStates() != null && !input.getRequiredStates().isEmpty() ) {
			requiredStates = input.getRequiredStates().toArray(BasicClaimableJobState[]::new);
		}
		return success(biz.saveDatumStreamRakeTask(id, input, requiredStates));
	}

	/**
	 * Delete a rake task.
	 *
	 * @param taskId
	 *        the ID of the task
	 * @return an empty result
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.DATUM_STREAM_TAG)
	@Operation(operationId = "cloudDatumStreamRakeTaskDelete",
			summary = "Delete a rake task",
			description = """
					Delete a rake task. A task that does not exist is ignored.

					""" + CloudIntegrationApiDocs.DATUM_STREAM_POLICY_NOTE,
			externalDocs = @ExternalDocumentation(description = "Cloud Datum Stream Rake Task delete",
					url = UserApiDocs.CLOUD_INTEGRATIONS_API_URL + "#cloud-datum-stream-rake-task-delete"))
	@ApiResponse(responseCode = "200", description = "The rake task was deleted.",
			content = @Content(schema = @Schema(implementation = ResultResponse.class),
					examples = @ExampleObject(name = "success", summary = "Success",
							value = ApiExamples.SUCCESS)))
	// @formatter:on
	@RequestMapping(value = "/datum-stream-rake-tasks/{taskId}", method = RequestMethod.DELETE)
	public Result<Void> deleteCloudDatumStreamRakeTask(@Parameter(
			description = "The ID of the task to delete.", example = "1") @PathVariable Long taskId) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongCompositePK(getCurrentActorUserId(), taskId);
		biz.deleteDatumStreamRakeTask(id);
		return success();
	}

	/**
	 * Update the state of a rake task.
	 *
	 * @param taskId
	 *        the ID of the task
	 * @param input
	 *        the state to save
	 * @return the task
	 */
	// @formatter:off
	@Tag(name = CloudIntegrationApiDocs.DATUM_STREAM_TAG)
	@Operation(operationId = "cloudDatumStreamRakeTaskStateSave",
			summary = "Start or stop a rake task",
			description = """
					Start a rake task with state `q`, or stop it with `c`.

					""" + CloudIntegrationApiDocs.TASK_STATE_NOTE + "\n\n"
							+ CloudIntegrationApiDocs.REQUIRED_STATES_NOTE + "\n"
							+ CloudIntegrationApiDocs.UNKNOWN_TASK_NOTE + "\n\n"
							+ CloudIntegrationApiDocs.DATUM_STREAM_POLICY_NOTE,
			externalDocs = @ExternalDocumentation(description = "Cloud Datum Stream Rake Task update state",
					url = UserApiDocs.CLOUD_INTEGRATIONS_API_URL + "#cloud-datum-stream-rake-task-update-state"))
	@io.swagger.v3.oas.annotations.parameters.RequestBody(
			content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE,
					examples = {
							@ExampleObject(name = "start", summary = "Start a task",
							value = CloudIntegrationApiExamples.TASK_STATE_INPUT),
							@ExampleObject(name = "stop", summary = "Stop a waiting task",
							value = CloudIntegrationApiExamples.TASK_STATE_STOP_INPUT) }))
	@ApiResponse(responseCode = "200", description = "The rake task.",
			useReturnTypeSchema = true,
			content = @Content(examples = @ExampleObject(name = "task", summary = "A rake task",
							value = CloudIntegrationApiExamples.RAKE_TASK)))
	// @formatter:on
	@RequestMapping(value = "/datum-stream-rake-tasks/{taskId}/state", method = RequestMethod.POST)
	public Result<CloudDatumStreamRakeTaskEntity> updateCloudDatumStreamRakeTaskState(
			@Parameter(description = "The ID of the task to update.",
					example = "1") @PathVariable Long taskId,
			@Valid @RequestBody CloudDatumStreamRakeTaskStateInput input) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongCompositePK(getCurrentActorUserId(), taskId);
		BasicClaimableJobState[] requiredStates = null;
		if ( input.getRequiredStates() != null && !input.getRequiredStates().isEmpty() ) {
			requiredStates = input.getRequiredStates().toArray(BasicClaimableJobState[]::new);
		}
		return success(biz.updateDatumStreamRakeTaskState(id, input.getState(), requiredStates));
	}

}
