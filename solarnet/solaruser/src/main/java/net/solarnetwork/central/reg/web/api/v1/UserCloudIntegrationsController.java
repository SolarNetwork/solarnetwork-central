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
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.WebRequest;
import jakarta.validation.Valid;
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
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.domain.LocalizedServiceInfo;
import net.solarnetwork.domain.Result;
import net.solarnetwork.domain.datum.Datum;

/**
 * Web service API for cloud integrations management.
 *
 * @author matt
 * @version 1.10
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
	 *        the {@link CloudIntegrationService} identifier to list the
	 *        available datum stream services
	 * @param locale
	 *        the desired locale
	 * @return the services
	 */
	@RequestMapping(value = "/services/datum-streams", method = RequestMethod.GET)
	public Result<Iterable<LocalizedServiceInfo>> availableCloudDatumStreamServicesForIntegration(
			@RequestParam("identifier") String identifier, Locale locale) {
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
	 *        the {@link CloudDatumStreamService} identifier to list the
	 *        available value filters
	 * @param locale
	 *        the desired locale
	 * @return the services
	 */
	@RequestMapping(value = "/services/datum-streams/data-filters", method = RequestMethod.GET)
	public Result<Iterable<LocalizedServiceInfo>> availableCloudDatumStreamFilters(
			@RequestParam("identifier") String identifier, Locale locale) {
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
	 *        the {@link CloudDatumStreamService} identifier to list the
	 *        available value filters
	 * @param locale
	 *        the desired locale
	 * @return the services
	 * @since 1.9
	 */
	@RequestMapping(value = "/services/datum-streams/validations", method = RequestMethod.GET)
	public Result<Iterable<LocalizedServiceInfo>> availableCloudDatumStreamValidations(
			@RequestParam("identifier") String identifier, Locale locale) {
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

	@RequestMapping(value = "/settings", method = RequestMethod.GET)
	public Result<UserSettingsEntity> viewUserSettings() {
		final UserCloudIntegrationsBiz biz = biz();
		var result = biz.settingsForUser(getCurrentActorUserId());
		return success(result);
	}

	@RequestMapping(value = "/settings", method = RequestMethod.PUT)
	public Result<UserSettingsEntity> saveUserSettings(
			@Valid @RequestBody UserSettingsEntityInput input) {
		final UserCloudIntegrationsBiz biz = biz();
		return success(biz.saveSettings(getCurrentActorUserId(), input));
	}

	@RequestMapping(value = "/settings", method = RequestMethod.DELETE)
	public Result<Void> deleteUserSettings() {
		final UserCloudIntegrationsBiz biz = biz();
		biz.deleteSettings(getCurrentActorUserId());
		return success();
	}

	/*-=======================
	 * Integrations
	 *-======================= */

	@RequestMapping(value = "/integrations", method = RequestMethod.GET)
	public Result<FilterResults<CloudIntegrationConfiguration, UserLongCompositePK>> listCloudIntegrationConfigurations(
			BasicFilter filter) {
		final UserCloudIntegrationsBiz biz = biz();
		var result = biz.listConfigurationsForUser(getCurrentActorUserId(), filter,
				CloudIntegrationConfiguration.class);
		return success(result);
	}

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

	@RequestMapping(value = "/integrations/{integrationId}", method = RequestMethod.GET)
	public Result<CloudIntegrationConfiguration> getCloudIntegrationConfiguration(
			@PathVariable Long integrationId) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongCompositePK(getCurrentActorUserId(), integrationId);
		return success(biz.configurationForId(id, CloudIntegrationConfiguration.class));
	}

	@RequestMapping(value = "/integrations/{integrationId}", method = RequestMethod.PUT)
	public Result<CloudIntegrationConfiguration> updateCloudIntegrationConfiguration(
			@PathVariable Long integrationId,
			@Valid @RequestBody CloudIntegrationConfigurationInput input) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongCompositePK(getCurrentActorUserId(), integrationId);
		return success(biz.saveConfiguration(id, input));
	}

	@RequestMapping(value = "/integrations/{integrationId}/serviceProperties",
			method = RequestMethod.PATCH)
	public Result<Map<String, ?>> mergeCloudIntegrationConfigurationServiceProperties(
			@PathVariable Long integrationId,
			@RequestParam(value = "mode", required = false, defaultValue = "Simple") MergeMode mode,
			@RequestBody Map<String, Object> serviceProperties) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongCompositePK(getCurrentActorUserId(), integrationId);
		return success(biz.mergeConfigurationServiceProperties(id, mode, serviceProperties,
				CloudIntegrationConfiguration.class));
	}

	@RequestMapping(value = "/integrations/{integrationId}/enabled/{enabled}",
			method = RequestMethod.POST)
	public Result<CloudIntegrationConfiguration> enableCloudIntegrationConfiguration(
			@PathVariable Long integrationId, @PathVariable boolean enabled) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongCompositePK(getCurrentActorUserId(), integrationId);
		biz.updateConfigurationEnabled(id, enabled, CloudIntegrationConfiguration.class);
		return success();
	}

	@RequestMapping(value = "/integrations/{integrationId}", method = RequestMethod.DELETE)
	public Result<Void> deleteCloudIntegrationConfiguration(@PathVariable Long integrationId) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongCompositePK(getCurrentActorUserId(), integrationId);
		biz.deleteConfiguration(id, CloudIntegrationConfiguration.class);
		return success();
	}

	/**
	 * Validate an integration service configuration.
	 *
	 * @param integrationId
	 *        the ID of the integration configuration to validate
	 * @param locale
	 *        the desired locale
	 * @return the services
	 */
	@RequestMapping(value = "/integrations/{integrationId}/validate", method = RequestMethod.GET)
	public Result<Void> validateIntegrationConfiguration(@PathVariable Long integrationId,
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
	 *        the integration ID
	 * @param datumStreamServiceIdentifier
	 *        the service identifier of the {@link CloudDatumStreamService} to
	 *        use; if not provided then the first service available for the
	 *        {@link CloudIntegrationService} specified in the specified
	 *        {@link CloudIntegrationConfiguration} will be used
	 * @param req
	 *        the HTTP request to obtain filter parameters from
	 * @return the values
	 */
	@RequestMapping(value = { "/integrations/{integrationId}/datum-data-values",
			"/integrations/{integrationId}/data-values" }, method = RequestMethod.GET)
	public Result<Iterable<CloudDataValue>> listCloudDatumStreamDataValues(
			@PathVariable Long integrationId, @RequestParam(value = "datumStreamServiceIdentifier",
					required = false) String datumStreamServiceIdentifier,
			WebRequest req) {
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

	@RequestMapping(value = "/datum-stream-mappings", method = RequestMethod.GET)
	public Result<FilterResults<CloudDatumStreamMappingConfiguration, UserLongCompositePK>> listCloudDatumStreamMappingConfigurations(
			BasicFilter filter) {
		final UserCloudIntegrationsBiz biz = biz();
		var result = biz.listConfigurationsForUser(getCurrentActorUserId(), filter,
				CloudDatumStreamMappingConfiguration.class);
		return success(result);
	}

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

	@RequestMapping(value = "/datum-stream-mappings/{datumStreamMappingId}", method = RequestMethod.GET)
	public Result<CloudDatumStreamMappingConfiguration> getCloudDatumStreamMappingConfiguration(
			@PathVariable Long datumStreamMappingId) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongCompositePK(getCurrentActorUserId(), datumStreamMappingId);
		return success(biz.configurationForId(id, CloudDatumStreamMappingConfiguration.class));
	}

	@RequestMapping(value = "/datum-stream-mappings/{datumStreamMappingId}", method = RequestMethod.PUT)
	public Result<CloudDatumStreamMappingConfiguration> updateCloudDatumStreamMappingConfiguration(
			@PathVariable Long datumStreamMappingId,
			@Valid @RequestBody CloudDatumStreamMappingConfigurationInput input) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongCompositePK(getCurrentActorUserId(), datumStreamMappingId);
		return success(biz.saveConfiguration(id, input));
	}

	@RequestMapping(value = "/datum-stream-mappings/{datumStreamMappingId}/serviceProperties",
			method = RequestMethod.PATCH)
	public Result<Map<String, ?>> mergeCloudDatumStreamMappingConfigurationServiceProperties(
			@PathVariable Long datumStreamMappingId,
			@RequestParam(value = "mode", required = false, defaultValue = "Simple") MergeMode mode,
			@RequestBody Map<String, Object> serviceProperties) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongCompositePK(getCurrentActorUserId(), datumStreamMappingId);
		return success(biz.mergeConfigurationServiceProperties(id, mode, serviceProperties,
				CloudDatumStreamMappingConfiguration.class));
	}

	@RequestMapping(value = "/datum-stream-mappings/{datumStreamMappingId}",
			method = RequestMethod.DELETE)
	public Result<Void> deleteCloudDatumStreamMappingConfiguration(
			@PathVariable Long datumStreamMappingId) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongCompositePK(getCurrentActorUserId(), datumStreamMappingId);
		biz.deleteConfiguration(id, CloudDatumStreamMappingConfiguration.class);
		return success();
	}

	/*-=================================
	 * Datum Stream Mapping / Properties
	 *-================================= */

	@RequestMapping(value = "/datum-stream-mappings/{datumStreamMappingId}/properties",
			method = RequestMethod.GET)
	public Result<FilterResults<CloudDatumStreamPropertyConfiguration, UserLongIntegerCompositePK>> listCloudDatumStreamPropertyConfigurations(
			@PathVariable Long datumStreamMappingId, BasicFilter filter) {
		final UserCloudIntegrationsBiz biz = biz();
		filter.setDatumStreamMappingId(datumStreamMappingId);
		var result = biz.listConfigurationsForUser(getCurrentActorUserId(), filter,
				CloudDatumStreamPropertyConfiguration.class);
		return success(result);
	}

	@RequestMapping(value = "/datum-stream-mappings/{datumStreamMappingId}/properties",
			method = RequestMethod.POST)
	public Result<List<CloudDatumStreamPropertyConfiguration>> replaceCloudDatumStreamPropertyConfigurations(
			@PathVariable Long datumStreamMappingId,
			@RequestBody List<@Valid CloudDatumStreamPropertyConfigurationInput> inputs) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongCompositePK(getCurrentActorUserId(), datumStreamMappingId);
		var result = biz.replaceDatumStreamPropertyConfiguration(id, inputs);
		return success(result);
	}

	@RequestMapping(value = "/datum-stream-mappings/{datumStreamMappingId}/properties/{index}",
			method = RequestMethod.GET)
	public Result<CloudDatumStreamPropertyConfiguration> getCloudDatumStreamPropertyConfiguration(
			@PathVariable Long datumStreamMappingId, @PathVariable Integer index) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongIntegerCompositePK(getCurrentActorUserId(), datumStreamMappingId, index);
		return success(biz.configurationForId(id, CloudDatumStreamPropertyConfiguration.class));
	}

	@RequestMapping(value = "/datum-stream-mappings/{datumStreamMappingId}/properties/{index}",
			method = RequestMethod.PUT)
	public Result<CloudDatumStreamPropertyConfiguration> updateCloudDatumStreamPropertyConfiguration(
			@PathVariable Long datumStreamMappingId, @PathVariable Integer index,
			@Valid @RequestBody CloudDatumStreamPropertyConfigurationInput input) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongIntegerCompositePK(getCurrentActorUserId(), datumStreamMappingId, index);
		return success(biz.saveConfiguration(id, input));
	}

	@RequestMapping(
			value = "/datum-stream-mappings/{datumStreamMappingId}/properties/{index}/enabled/{enabled}",
			method = RequestMethod.POST)
	public Result<CloudDatumStreamPropertyConfiguration> enableCloudDatumStreamPropertyConfiguration(
			@PathVariable Long datumStreamMappingId, @PathVariable Integer index,
			@PathVariable boolean enabled) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongIntegerCompositePK(getCurrentActorUserId(), datumStreamMappingId, index);
		biz.updateConfigurationEnabled(id, enabled, CloudDatumStreamPropertyConfiguration.class);
		return success();
	}

	@RequestMapping(value = "/datum-stream-mappings/{datumStreamMappingId}/properties/{index}",
			method = RequestMethod.DELETE)
	public Result<Void> deleteCloudDatumStreamPropertyConfiguration(
			@PathVariable Long datumStreamMappingId, @PathVariable Integer index) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongIntegerCompositePK(getCurrentActorUserId(), datumStreamMappingId, index);
		biz.deleteConfiguration(id, CloudDatumStreamPropertyConfiguration.class);
		return success();
	}

	/*-=======================
	 * Datum Stream
	 *-======================= */

	@RequestMapping(value = "/datum-streams", method = RequestMethod.GET)
	public Result<FilterResults<CloudDatumStreamConfiguration, UserLongCompositePK>> listCloudDatumStreamConfigurations(
			BasicFilter filter) {
		final UserCloudIntegrationsBiz biz = biz();
		var result = biz.listConfigurationsForUser(getCurrentActorUserId(), filter,
				CloudDatumStreamConfiguration.class);
		return success(result);
	}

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

	@RequestMapping(value = "/datum-streams/{datumStreamId}", method = RequestMethod.GET)
	public Result<CloudDatumStreamConfiguration> getCloudDatumStreamConfiguration(
			@PathVariable Long datumStreamId) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongCompositePK(getCurrentActorUserId(), datumStreamId);
		return success(biz.configurationForId(id, CloudDatumStreamConfiguration.class));
	}

	@RequestMapping(value = "/datum-streams/{datumStreamId}", method = RequestMethod.PUT)
	public Result<CloudDatumStreamConfiguration> updateCloudDatumStreamConfiguration(
			@PathVariable Long datumStreamId,
			@Valid @RequestBody CloudDatumStreamConfigurationInput input) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongCompositePK(getCurrentActorUserId(), datumStreamId);
		return success(biz.saveConfiguration(id, input));
	}

	@RequestMapping(value = "/datum-streams/{datumStreamId}/serviceProperties",
			method = RequestMethod.PATCH)
	public Result<Map<String, ?>> mergeCloudDatumStreamConfigurationServiceProperties(
			@PathVariable Long datumStreamId,
			@RequestParam(value = "mode", required = false, defaultValue = "Simple") MergeMode mode,
			@RequestBody Map<String, Object> serviceProperties) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongCompositePK(getCurrentActorUserId(), datumStreamId);
		return success(biz.mergeConfigurationServiceProperties(id, mode, serviceProperties,
				CloudDatumStreamConfiguration.class));
	}

	@RequestMapping(value = "/datum-streams/{datumStreamId}/enabled/{enabled}",
			method = RequestMethod.POST)
	public Result<CloudDatumStreamConfiguration> enableCloudDatumStreamConfiguration(
			@PathVariable Long datumStreamId, @PathVariable boolean enabled) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongCompositePK(getCurrentActorUserId(), datumStreamId);
		biz.updateConfigurationEnabled(id, enabled, CloudDatumStreamConfiguration.class);
		return success();
	}

	@RequestMapping(value = "/datum-streams/{datumStreamId}", method = RequestMethod.DELETE)
	public Result<Void> deleteCloudDatumStreamConfiguration(@PathVariable Long datumStreamId) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongCompositePK(getCurrentActorUserId(), datumStreamId);
		biz.deleteConfiguration(id, CloudDatumStreamConfiguration.class);
		return success();
	}

	/*-=======================
	 * Datum Stream Settings
	 *-======================= */

	@RequestMapping(value = "/datum-streams/default-settings", method = RequestMethod.GET)
	public Result<CloudDatumStreamSettings> getDefaultCloudDatumStreamSettings() {
		final UserCloudIntegrationsBiz biz = biz();
		return success(biz.defaultDatumStreamSettings());
	}

	@RequestMapping(value = "/datum-streams/{datumStreamId}/settings", method = RequestMethod.GET)
	public Result<CloudDatumStreamSettingsEntity> getCloudDatumStreamSettings(
			@PathVariable Long datumStreamId) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongCompositePK(getCurrentActorUserId(), datumStreamId);
		return success(biz.configurationForId(id, CloudDatumStreamSettingsEntity.class));
	}

	@RequestMapping(value = "/datum-streams/settings", method = RequestMethod.GET)
	public Result<FilterResults<CloudDatumStreamSettingsEntity, UserLongCompositePK>> listCloudDatumStreamSettings(
			BasicFilter filter) {
		final UserCloudIntegrationsBiz biz = biz();
		var result = biz.listConfigurationsForUser(getCurrentActorUserId(), filter,
				CloudDatumStreamSettingsEntity.class);
		return success(result);
	}

	@RequestMapping(value = "/datum-streams/{datumStreamId}/settings", method = RequestMethod.PUT)
	public Result<CloudDatumStreamSettingsEntity> saveCloudDatumStreamSettings(
			@PathVariable Long datumStreamId,
			@Valid @RequestBody CloudDatumStreamSettingsEntityInput input) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongCompositePK(getCurrentActorUserId(), datumStreamId);
		return success(biz.saveConfiguration(id, input));
	}

	@RequestMapping(value = "/datum-streams/{datumStreamId}/settings", method = RequestMethod.DELETE)
	public Result<Void> deleteCloudDatumStreamSettings(@PathVariable Long datumStreamId) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongCompositePK(getCurrentActorUserId(), datumStreamId);
		biz.deleteConfiguration(id, CloudDatumStreamSettingsEntity.class);
		return success();
	}

	/*-=======================
	 * Datum Stream datum
	 *-======================= */

	/**
	 * List the data values for a datum stream service and an optional filter.
	 *
	 * @param datumStreamId
	 *        the datum stream ID
	 * @return the result
	 */
	@RequestMapping(value = "/datum-streams/{datumStreamId}/latest-datum", method = RequestMethod.GET)
	public Result<Iterable<Datum>> cloudDatumStreamLatestDatum(@PathVariable Long datumStreamId) {
		final UserCloudIntegrationsBiz biz = biz();
		return success(biz.latestDatumStreamDatumForId(
				new UserLongCompositePK(getCurrentActorUserId(), datumStreamId)));
	}

	/**
	 * List the data values for a datum stream service and an optional filter.
	 *
	 * @param datumStreamId
	 *        the datum stream ID
	 * @return the result
	 */
	@RequestMapping(value = "/datum-streams/{datumStreamId}/datum", method = RequestMethod.GET)
	public Result<CloudDatumStreamQueryResult> cloudDatumStreamListDatum(
			@PathVariable Long datumStreamId, BasicQueryFilter filter) {
		final UserCloudIntegrationsBiz biz = biz();
		return success(biz.listDatumStreamDatum(
				new UserLongCompositePK(getCurrentActorUserId(), datumStreamId), filter));
	}

	/*-=======================
	 * Datum Stream Poll Tasks
	 *-======================= */

	@RequestMapping(value = "/datum-stream-poll-tasks", method = RequestMethod.GET)
	public Result<FilterResults<CloudDatumStreamPollTaskEntity, UserLongCompositePK>> listCloudDatumStreamPollTasks(
			BasicFilter filter) {
		final UserCloudIntegrationsBiz biz = biz();
		var result = biz.listDatumStreamPollTasksForUser(getCurrentActorUserId(), filter);
		return success(result);
	}

	@RequestMapping(value = "/datum-stream-poll-tasks/{datumStreamId}", method = RequestMethod.PUT)
	public Result<CloudDatumStreamPollTaskEntity> updateCloudDatumStreamPollTask(
			@PathVariable Long datumStreamId,
			@Valid @RequestBody CloudDatumStreamPollTaskEntityInput input) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongCompositePK(getCurrentActorUserId(), datumStreamId);
		BasicClaimableJobState[] requiredStates = null;
		if ( input.getRequiredStates() != null && !input.getRequiredStates().isEmpty() ) {
			requiredStates = input.getRequiredStates().toArray(BasicClaimableJobState[]::new);
		}
		return success(biz.saveDatumStreamPollTask(id, input, requiredStates));
	}

	@RequestMapping(value = "/datum-stream-poll-tasks/{datumStreamId}", method = RequestMethod.DELETE)
	public Result<Void> deleteCloudDatumStreamPollTask(@PathVariable Long datumStreamId) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongCompositePK(getCurrentActorUserId(), datumStreamId);
		biz.deleteDatumStreamPollTask(id);
		return success();
	}

	@RequestMapping(value = "/datum-stream-poll-tasks/{datumStreamId}/state",
			method = RequestMethod.POST)
	public Result<CloudDatumStreamPollTaskEntity> updateCloudDatumStreamPollTaskState(
			@PathVariable Long datumStreamId,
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

	@RequestMapping(value = "/datum-stream-rake-tasks", method = RequestMethod.GET)
	public Result<FilterResults<CloudDatumStreamRakeTaskEntity, UserLongCompositePK>> listCloudDatumStreamRakeTasks(
			BasicFilter filter) {
		final UserCloudIntegrationsBiz biz = biz();
		var result = biz.listDatumStreamRakeTasksForUser(getCurrentActorUserId(), filter);
		return success(result);
	}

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

	@RequestMapping(value = "/datum-stream-rake-tasks/{datumStreamId}/tasks",
			method = RequestMethod.POST)
	public Result<List<CloudDatumStreamRakeTaskEntity>> replaceCloudDatumStreamRakeTasks(
			@PathVariable Long datumStreamId,
			@RequestBody List<@Valid CloudDatumStreamRakeTaskEntityBaseInput> inputs) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongCompositePK(getCurrentActorUserId(), datumStreamId);
		var result = biz.replaceDatumStreamRakeTasks(id, inputs);
		return success(result);
	}

	@RequestMapping(value = "/datum-stream-rake-tasks/{taskId}", method = RequestMethod.GET)
	public Result<CloudDatumStreamRakeTaskEntity> getCloudDatumStreamRakeTask(
			@PathVariable Long taskId) {
		final UserCloudIntegrationsBiz biz = biz();
		final BasicFilter filter = new BasicFilter();
		filter.setTaskId(taskId);
		var result = biz.listDatumStreamRakeTasksForUser(getCurrentActorUserId(), filter);
		return success(result.getReturnedResultCount() > 0 ? result.iterator().next() : null);
	}

	@RequestMapping(value = "/datum-stream-rake-tasks/{taskId}", method = RequestMethod.PUT)
	public Result<CloudDatumStreamRakeTaskEntity> updateCloudDatumStreamRakeTask(
			@PathVariable Long taskId, @Valid @RequestBody CloudDatumStreamRakeTaskEntityInput input) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongCompositePK(getCurrentActorUserId(), taskId);
		BasicClaimableJobState[] requiredStates = null;
		if ( input.getRequiredStates() != null && !input.getRequiredStates().isEmpty() ) {
			requiredStates = input.getRequiredStates().toArray(BasicClaimableJobState[]::new);
		}
		return success(biz.saveDatumStreamRakeTask(id, input, requiredStates));
	}

	@RequestMapping(value = "/datum-stream-rake-tasks/{taskId}", method = RequestMethod.DELETE)
	public Result<Void> deleteCloudDatumStreamRakeTask(@PathVariable Long taskId) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongCompositePK(getCurrentActorUserId(), taskId);
		biz.deleteDatumStreamRakeTask(id);
		return success();
	}

	@RequestMapping(value = "/datum-stream-rake-tasks/{taskId}/state", method = RequestMethod.POST)
	public Result<CloudDatumStreamRakeTaskEntity> updateCloudDatumStreamRakeTaskState(
			@PathVariable Long taskId, @Valid @RequestBody CloudDatumStreamRakeTaskStateInput input) {
		final UserCloudIntegrationsBiz biz = biz();
		var id = new UserLongCompositePK(getCurrentActorUserId(), taskId);
		BasicClaimableJobState[] requiredStates = null;
		if ( input.getRequiredStates() != null && !input.getRequiredStates().isEmpty() ) {
			requiredStates = input.getRequiredStates().toArray(BasicClaimableJobState[]::new);
		}
		return success(biz.updateDatumStreamRakeTaskState(id, input.getState(), requiredStates));
	}

}
